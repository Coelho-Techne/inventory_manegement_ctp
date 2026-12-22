package com.coelhotechne.inventory_management_ctp.modules.globalClass.crypto;

import java.util.Base64;

final class CryptoKeys {
    static final int KEY_BYTES = 32;

    private CryptoKeys() {
    }

    static byte[] decode(String base64, String name) {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(base64 == null ? "" : base64.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(name + " must be Base64");
        }
        if (key.length != KEY_BYTES) {
            throw new IllegalStateException(name + " must have exactly " + KEY_BYTES + " bytes (openssl rand -base64 32)");
        }
        return key;
    }
}
