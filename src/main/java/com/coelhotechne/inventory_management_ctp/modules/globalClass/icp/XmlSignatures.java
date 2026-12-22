package com.coelhotechne.inventory_management_ctp.modules.globalClass.icp;

import com.coelhotechne.inventory_management_ctp.modules.globalClass.exceptions.BusinessRuleException;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.crypto.*;
import javax.xml.crypto.dsig.*;
import javax.xml.crypto.dsig.dom.DOMValidateContext;
import javax.xml.crypto.dsig.keyinfo.KeyInfo;
import javax.xml.crypto.dsig.keyinfo.X509Data;
import java.security.Key;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

//Assinatura XMLDSig no padrao da NF-e: Signature irma do elemento assinado, uma unica referencia "#Id" para ele,
//transformacoes enveloped + C14N, RSA-SHA1 ou RSA-SHA256 e certificado no KeyInfo.
//Devolve os certificados do KeyInfo (o do signatario primeiro); a cadeia e conferida por IcpBrasilTrust
public final class XmlSignatures {
    private static final String C14N = CanonicalizationMethod.INCLUSIVE;
    private static final Set<String> SIGNATURE_METHODS = Set.of(SignatureMethod.RSA_SHA1, SignatureMethod.RSA_SHA256);
    private static final Set<String> DIGEST_METHODS = Set.of(DigestMethod.SHA1, DigestMethod.SHA256);
    private static final List<String> TRANSFORMS = List.of(Transform.ENVELOPED, C14N);

    public enum Reason { UNSIGNED, MULTIPLE, MALFORMED, NOT_STANDARD, WRONG_REFERENCE, ALTERED }

    //Motivo tipado: cada uso pode trocar a mensagem pela sua
    public static class Failure extends BusinessRuleException {
        private final Reason reason;

        Failure(Reason reason, String detail) {
            super(detail);
            this.reason = reason;
        }

        public Reason reason() {
            return reason;
        }
    }

    private XmlSignatures() {
    }

    public static List<X509Certificate> verify(Element signed, String subject) {
        String id = signed.getAttribute("Id");
        Element signature = signatureOf(signed, subject);
        signed.setIdAttribute("Id", true);

        CapturingKeySelector keys = new CapturingKeySelector();
        DOMValidateContext context = new DOMValidateContext(keys, signature);
        context.setIdAttributeNS(signed, null, "Id");
        //O padrao da NF-e usa SHA-1, recusado pela validacao segura do Java. As protecoes dela sao aplicadas aqui
        //de forma mais restrita: so um Reference, para o elemento esperado, com as duas transformacoes do padrao
        context.setProperty("org.jcp.xml.dsig.secureValidation", Boolean.FALSE);
        boolean valid;
        try {
            XMLSignature xml = XMLSignatureFactory.getInstance("DOM").unmarshalXMLSignature(context);
            checkStructure(xml.getSignedInfo(), id, subject);
            valid = xml.validate(context);
        } catch (MarshalException | XMLSignatureException | ClassCastException e) {
            throw new Failure(Reason.MALFORMED, subject + " digital signature is malformed");
        }
        if (!valid) {
            throw new Failure(Reason.ALTERED, subject + " digital signature is invalid: the XML was changed after it was signed");
        }
        return List.copyOf(keys.certificates);
    }

    private static Element signatureOf(Element signed, String subject) {
        Element found = null;
        for (Node n = signed.getParentNode().getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element e && XMLSignature.XMLNS.equals(e.getNamespaceURI()) && "Signature".equals(e.getLocalName())) {
                if (found != null) {
                    throw new Failure(Reason.MULTIPLE, subject + " has more than one digital signature");
                }
                found = e;
            }
        }
        if (found == null) {
            throw new Failure(Reason.UNSIGNED, subject + " XML is not digitally signed");
        }
        return found;
    }

    private static void checkStructure(SignedInfo info, String id, String subject) {
        if (!C14N.equals(info.getCanonicalizationMethod().getAlgorithm())
                || !SIGNATURE_METHODS.contains(info.getSignatureMethod().getAlgorithm())
                || info.getReferences().size() != 1) {
            throw new Failure(Reason.NOT_STANDARD, subject + " digital signature does not follow the NF-e standard");
        }
        Reference reference = (Reference) info.getReferences().get(0);
        List<String> transforms = new ArrayList<>();
        for (Object t : reference.getTransforms()) {
            transforms.add(((Transform) t).getAlgorithm());
        }
        if (id.isEmpty() || !("#" + id).equals(reference.getURI()) || !TRANSFORMS.equals(transforms)
                || !DIGEST_METHODS.contains(reference.getDigestMethod().getAlgorithm())) {
            throw new Failure(Reason.WRONG_REFERENCE, subject + " digital signature does not cover the signed data");
        }
    }

    //Usa o certificado que vem no proprio XML (KeyInfo/X509Data) e guarda a lista para conferir a cadeia
    private static final class CapturingKeySelector extends KeySelector {
        private final List<X509Certificate> certificates = new ArrayList<>();

        @Override
        public KeySelectorResult select(KeyInfo keyInfo, Purpose purpose, AlgorithmMethod method, XMLCryptoContext context)
                throws KeySelectorException {
            if (keyInfo == null) {
                throw new KeySelectorException("No KeyInfo");
            }
            certificates.clear();
            for (Object item : keyInfo.getContent()) {
                if (item instanceof X509Data data) {
                    for (Object value : data.getContent()) {
                        if (value instanceof X509Certificate certificate) {
                            certificates.add(certificate);
                        }
                    }
                }
            }
            if (certificates.isEmpty()) {
                throw new KeySelectorException("No X509Certificate in KeyInfo");
            }
            Key key = certificates.get(0).getPublicKey();
            return () -> key;
        }
    }
}
