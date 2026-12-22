package com.coelhotechne.inventory_management_ctp.modules.globalClass.icp;

import com.coelhotechne.inventory_management_ctp.modules.globalClass.exceptions.BusinessRuleException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.security.cert.CRLReason;
import java.security.cert.CertificateFactory;
import java.security.cert.X509CRL;
import java.security.cert.X509CRLEntry;
import java.security.cert.X509Certificate;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

//Revogacao pelas LCRs das ACs (RFC 5280 secao 6.3, simplificada): cada certificado da cadeia, menos a raiz,
//e conferido na LCR publicada pela AC que o emitiu. A LCR precisa ser da AC emissora (nome e assinatura) e estar
//em vigor; fica em cache ate a proxima atualizacao anunciada nela.
//Data: revogacao anterior ao momento informado recusa (assinatura feita depois da revogacao). Comprometimento de
//chave recusa sempre: quem tem a chave vazada pode assinar com data antiga
@Component
public class CrlRevocationChecker {
    private static final Logger log = LoggerFactory.getLogger(CrlRevocationChecker.class);
    private static final Duration CLOCK_SKEW = Duration.ofMinutes(5);
    private static final Set<CRLReason> ALWAYS_REVOKED = Set.of(CRLReason.KEY_COMPROMISE, CRLReason.CA_COMPROMISE,
            CRLReason.AA_COMPROMISE);

    private final CrlFetcher fetcher;
    private final IcpBrasilProperties.Crl properties;
    private final Clock clock;
    private final Map<URI, Cached> cache = new ConcurrentHashMap<>();
    private final Map<URI, Instant> failures = new ConcurrentHashMap<>();
    private final Map<URI, Object> locks = new ConcurrentHashMap<>();

    @Autowired
    public CrlRevocationChecker(CrlFetcher fetcher, IcpBrasilProperties properties) {
        this(fetcher, properties, Clock.systemUTC());
    }

    public CrlRevocationChecker(CrlFetcher fetcher, IcpBrasilProperties properties, Clock clock) {
        this.fetcher = fetcher;
        this.properties = properties.crl();
        this.clock = clock;
    }

    //Certificado revogado
    public static class Revoked extends BusinessRuleException {
        private final boolean holder;

        Revoked(boolean holder, String detail) {
            super(detail);
            this.holder = holder;
        }

        //true: o proprio certificado do titular; false: uma AC da cadeia
        public boolean holder() {
            return holder;
        }
    }

    private record Cached(X509CRL crl, Instant nextUpdate) {
    }

    public boolean enabled() {
        return properties.enabled();
    }

    //path: do titular ate a ultima AC antes da raiz; root: a raiz (emissora do ultimo certificado do path)
    public void check(List<X509Certificate> path, X509Certificate root, Instant at) {
        for (int i = 0; i < path.size(); i++) {
            X509Certificate certificate = path.get(i);
            X509Certificate issuer = i + 1 < path.size() ? path.get(i + 1) : root;
            X509CRL crl = crlFor(certificate, issuer);
            if (crl == null) {
                continue; //fail-open: ja registrado
            }
            X509CRLEntry entry = crl.getRevokedCertificate(certificate);
            if (entry == null || entry.getRevocationReason() == CRLReason.REMOVE_FROM_CRL) {
                continue;
            }
            boolean always = entry.getRevocationReason() != null && ALWAYS_REVOKED.contains(entry.getRevocationReason());
            if (always || !entry.getRevocationDate().toInstant().isAfter(at)) {
                throw new Revoked(i == 0, i == 0 ? "Certificate was revoked by the issuing authority"
                        : "A certificate authority in the chain was revoked");
            }
        }
    }

    private X509CRL crlFor(X509Certificate certificate, X509Certificate issuer) {
        List<URI> addresses = CrlDistributionPoints.of(certificate);
        if (addresses.isEmpty()) {
            //Certificados da ICP-Brasil sempre trazem o endereco da LCR (DOC-ICP-04)
            throw new BusinessRuleException("Certificate has no revocation list address");
        }
        Instant now = clock.instant();
        X509CRL stale = null;
        long retryAfter = properties.retryAfterFailure().toSeconds();
        for (URI address : addresses) {
            Cached cached = cache.get(address);
            if (cached != null && cached.nextUpdate().isAfter(now)) {
                return cached.crl();
            }
            synchronized (locks.computeIfAbsent(address, a -> new Object())) {
                cached = cache.get(address);
                if (cached != null && cached.nextUpdate().isAfter(now)) {
                    return cached.crl();
                }
                Instant failedAt = failures.get(address);
                boolean recentlyFailed = failedAt != null && failedAt.plus(properties.retryAfterFailure()).isAfter(now);
                if (!recentlyFailed) {
                    try {
                        X509CRL crl = download(address, issuer, now);
                        Instant next = crl.getNextUpdate() == null ? now.plus(Duration.ofHours(1)) : crl.getNextUpdate().toInstant();
                        if (next.isAfter(now)) {
                            cache.put(address, new Cached(crl, next));
                            failures.remove(address);
                            return crl;
                        }
                        //A AC publicou uma LCR ja vencida: vale como copia antiga
                        cached = new Cached(crl, next);
                        log.warn("CRL {} is past its next update ({})", address, next);
                    } catch (Exception e) {
                        failures.put(address, now);
                        log.warn("Could not use CRL {}: {}", address, e.getMessage());
                    }
                } else {
                    retryAfter = Math.min(retryAfter, Duration.between(now, failedAt.plus(properties.retryAfterFailure())).toSeconds());
                }
                if (cached != null && cached.nextUpdate().plus(properties.staleGrace()).isAfter(now) && stale == null) {
                    stale = cached.crl();
                }
            }
        }
        if (stale != null) {
            log.warn("Using a CRL past its next update for {} (issuing authority unreachable)", certificate.getIssuerX500Principal());
            return stale;
        }
        if (properties.failOpen()) {
            log.warn("Revocation of {} not checked: CRL unavailable (fail-open)", certificate.getSubjectX500Principal());
            return null;
        }
        throw new RevocationUnavailableException(
                "Could not check whether the certificate was revoked (the certificate authority's revocation list is unavailable); try again later",
                retryAfter);
    }

    private X509CRL download(URI address, X509Certificate issuer, Instant now) throws Exception {
        byte[] bytes = fetcher.fetch(address);
        X509CRL crl = (X509CRL) CertificateFactory.getInstance("X.509").generateCRL(new ByteArrayInputStream(bytes));
        if (!crl.getIssuerX500Principal().equals(issuer.getSubjectX500Principal())) {
            throw new IllegalStateException("CRL was issued by " + crl.getIssuerX500Principal() + ", not by the certificate issuer");
        }
        //Assinatura da propria AC emissora: uma LCR trocada no caminho (HTTP) nao passa
        crl.verify(issuer.getPublicKey());
        if (crl.getThisUpdate().toInstant().isAfter(now.plus(CLOCK_SKEW))) {
            throw new IllegalStateException("CRL thisUpdate is in the future");
        }
        log.info("Downloaded CRL {} ({} bytes, next update {})", address, bytes.length, crl.getNextUpdate());
        return crl;
    }
}
