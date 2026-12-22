package com.coelhotechne.inventory_management_ctp.modules.globalClass.icp;

import com.coelhotechne.inventory_management_ctp.modules.globalClass.exceptions.BusinessRuleException;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.security.cert.*;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.*;

//Confere se um certificado foi emitido por uma AC da ICP-Brasil, era valido numa data (cadeia ate uma raiz
//incluida) e nao foi revogado (LCRs das ACs, CrlRevocationChecker)
@Component
@EnableConfigurationProperties(IcpBrasilProperties.class)
public class IcpBrasilTrust {
    private static final int MIN_RSA_BITS = 2048;

    private final Set<TrustAnchor> anchors;
    private final List<X509Certificate> intermediates;
    private final CrlRevocationChecker revocation;

    public IcpBrasilTrust(IcpBrasilProperties properties, CrlRevocationChecker revocation) {
        List<X509Certificate> roots = read(properties.trustRoots());
        if (roots.isEmpty()) {
            throw new IllegalStateException("No ICP-Brasil root certificate in app.icp-brasil.trust-roots");
        }
        Set<TrustAnchor> set = new HashSet<>();
        roots.forEach(r -> set.add(new TrustAnchor(r, null)));
        this.anchors = Set.copyOf(set);
        this.intermediates = List.copyOf(read(properties.intermediates()));
        this.revocation = revocation;
    }

    //Cadeia nao chega a ICP-Brasil, ou o certificado nao era valido na data
    public static class Untrusted extends BusinessRuleException {
        Untrusted(String detail) {
            super(detail);
        }
    }

    //certificates: o do titular primeiro; os demais (se vierem) ajudam a montar a cadeia.
    //at: momento em que o certificado precisava estar valido e nao revogado
    public void validate(List<X509Certificate> certificates, Instant at) {
        X509Certificate holder = certificates.get(0);
        if (!(holder.getPublicKey() instanceof RSAPublicKey rsa) || rsa.getModulus().bitLength() < MIN_RSA_BITS) {
            throw new BusinessRuleException("Certificate uses a weak key");
        }
        boolean[] usage = holder.getKeyUsage();
        if (usage != null && !usage[0] && !usage[1]) {
            throw new BusinessRuleException("Certificate is not meant for digital signatures");
        }
        PKIXCertPathBuilderResult result;
        try {
            X509CertSelector target = new X509CertSelector();
            target.setCertificate(holder);
            PKIXBuilderParameters parameters = new PKIXBuilderParameters(anchors, target);
            List<X509Certificate> pool = new ArrayList<>(intermediates);
            pool.addAll(certificates);
            parameters.addCertStore(CertStore.getInstance("Collection", new CollectionCertStoreParameters(pool)));
            parameters.setDate(Date.from(at));
            //Revogacao conferida depois, so para uma cadeia ja aceita (os enderecos de LCR vem de ACs credenciadas)
            parameters.setRevocationEnabled(false);
            result = (PKIXCertPathBuilderResult) CertPathBuilder.getInstance("PKIX").build(parameters);
        } catch (CertPathBuilderException e) {
            throw new Untrusted("Certificate was not issued by ICP-Brasil or was not valid on the date");
        } catch (Exception e) {
            throw new IllegalStateException("Could not validate the certificate chain", e);
        }
        if (revocation.enabled()) {
            @SuppressWarnings("unchecked")
            List<X509Certificate> path = (List<X509Certificate>) result.getCertPath().getCertificates();
            revocation.check(path, result.getTrustAnchor().getTrustedCert(), at);
        }
    }

    private static List<X509Certificate> read(Resource resource) {
        if (resource == null || !resource.exists()) {
            return List.of();
        }
        try (InputStream in = resource.getInputStream()) {
            List<X509Certificate> result = new ArrayList<>();
            for (Certificate c : CertificateFactory.getInstance("X.509").generateCertificates(in)) {
                result.add((X509Certificate) c);
            }
            return result;
        } catch (IOException | CertificateException e) {
            throw new IllegalStateException("Could not read certificates from " + resource, e);
        }
    }
}
