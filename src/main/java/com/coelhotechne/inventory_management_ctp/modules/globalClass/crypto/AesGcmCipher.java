package com.coelhotechne.inventory_management_ctp.modules.globalClass.crypto;

import org.springframework.stereotype.Component;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

//AES-256-GCM: cifra e autentica. Formato gravado: "v1:" + Base64(IV de 12 bytes + texto cifrado + tag de 16 bytes)
@Component
public class AesGcmCipher {
    private static final String PREFIX = "v1:";
    private static final int IV_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final byte[] AAD = "inventory-management-ctp:v1".getBytes(StandardCharsets.UTF_8);

    private final SecretKey key;
    private final SecureRandom random;

    public AesGcmCipher(CryptoProperties properties, SecureRandom random) {
        byte[] dataKey = CryptoKeys.decode(properties.dataKey(), "DATA_ENCRYPTION_KEY");
        if (MessageDigest.isEqual(dataKey, CryptoKeys.decode(properties.indexKey(), "BLIND_INDEX_KEY"))) {
            throw new IllegalStateException("DATA_ENCRYPTION_KEY and BLIND_INDEX_KEY must be different");
        }
        this.key = new SecretKeySpec(dataKey, "AES");
        this.random = random;
    }

    public String encrypt(String plain) {
        if (plain == null) {
            return null;
        }
        try {
            //IV novo a cada gravacao: o mesmo CPF gera textos cifrados diferentes
            byte[] iv = new byte[IV_BYTES];
            random.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(AAD);
            byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));
            return PREFIX + Base64.getEncoder().encodeToString(ByteBuffer.allocate(IV_BYTES + encrypted.length)
                    .put(iv).put(encrypted).array());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Could not encrypt value", e);
        }
    }

    public String decrypt(String stored) {
        //Valor gravado antes da criptografia: e cifrado na proxima alteracao do registro
        if (stored == null || !stored.startsWith(PREFIX)) {
            return stored;
        }
        try {
            byte[] data = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, data, 0, IV_BYTES));
            cipher.updateAAD(AAD);
            return new String(cipher.doFinal(data, IV_BYTES, data.length - IV_BYTES), StandardCharsets.UTF_8);
        } catch (AEADBadTagException e) {
            throw new IllegalStateException("Encrypted value was altered or the key is wrong");
        } catch (GeneralSecurityException | IllegalArgumentException e) {
            throw new IllegalStateException("Could not decrypt value", e);
        }
    }
}
