package com.coelhotechne.inventory_management_ctp.modules.globalClass.crypto;

import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

//HMAC-SHA256 com chave propria: permite buscar e garantir unicidade de um campo cifrado sem decifrar.
//Sem a chave, o hash de um CPF nao pode ser recalculado por quem copiar o banco
@Component
public class BlindIndex {
    private final SecretKeySpec key;

    public BlindIndex(CryptoProperties properties) {
        this.key = new SecretKeySpec(CryptoKeys.decode(properties.indexKey(), "BLIND_INDEX_KEY"), "HmacSHA256");
    }

    public String hash(String normalizedValue) {
        if (normalizedValue == null) {
            return null;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal(normalizedValue.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not compute blind index", e);
        }
    }
}
