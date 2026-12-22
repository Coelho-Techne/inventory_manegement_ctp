package com.coelhotechne.inventory_management_ctp.modules.globalClass.icp;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;

//Enderecos HTTP(S) de LCR do certificado (extensao cRLDistributionPoints, 2.5.29.31, RFC 5280 4.2.1.13).
//Le so o necessario do DER: os fullName do tipo uniformResourceIdentifier ([6] IA5String)
public final class CrlDistributionPoints {
    private static final String OID = "2.5.29.31";

    private CrlDistributionPoints() {
    }

    public static List<URI> of(X509Certificate certificate) {
        byte[] extension = certificate.getExtensionValue(OID);
        if (extension == null) {
            return List.of();
        }
        List<URI> result = new ArrayList<>();
        try {
            Der octets = Der.read(extension, 0);              // OCTET STRING
            Der points = Der.read(octets.body(), 0);          // SEQUENCE OF DistributionPoint
            for (Der point : points.children()) {             // DistributionPoint ::= SEQUENCE
                for (Der field : point.children()) {
                    if (field.tag() != 0xA0) {                // [0] distributionPoint (reasons/cRLIssuer ignorados)
                        continue;
                    }
                    for (Der name : field.children()) {
                        if (name.tag() != 0xA0) {             // [0] fullName (nameRelativeToCRLIssuer ignorado)
                            continue;
                        }
                        for (Der general : name.children()) {
                            if (general.tag() == 0x86) {      // [6] uniformResourceIdentifier
                                String value = new String(general.body(), StandardCharsets.US_ASCII).trim();
                                String lower = value.toLowerCase();
                                if (lower.startsWith("http://") || lower.startsWith("https://")) {
                                    result.add(URI.create(value));
                                }
                            }
                        }
                    }
                }
            }
        } catch (RuntimeException e) {
            //Extensao malformada: tratada como ausente (o certificado fica sem como conferir revogacao)
            return List.of();
        }
        return List.copyOf(result);
    }

    private record Der(int tag, byte[] data, int start, int length, int end) {
        static Der read(byte[] data, int offset) {
            int tag = data[offset] & 0xFF;
            int lengthByte = data[offset + 1] & 0xFF;
            int position = offset + 2;
            int length;
            if (lengthByte < 0x80) {
                length = lengthByte;
            } else {
                int count = lengthByte & 0x7F;
                if (count == 0 || count > 4) {
                    throw new IllegalArgumentException("Unsupported DER length");
                }
                length = 0;
                for (int i = 0; i < count; i++) {
                    length = (length << 8) | (data[position++] & 0xFF);
                }
            }
            if (length < 0 || position + length > data.length) {
                throw new IllegalArgumentException("DER length out of bounds");
            }
            return new Der(tag, data, position, length, position + length);
        }

        byte[] body() {
            byte[] copy = new byte[length];
            System.arraycopy(data, start, copy, 0, length);
            return copy;
        }

        List<Der> children() {
            List<Der> list = new ArrayList<>();
            for (int p = start; p < end; ) {
                Der child = read(data, p);
                list.add(child);
                p = child.end();
            }
            return list;
        }
    }
}
