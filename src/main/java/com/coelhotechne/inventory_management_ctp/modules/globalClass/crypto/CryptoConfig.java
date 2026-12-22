package com.coelhotechne.inventory_management_ctp.modules.globalClass.crypto;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;
import java.security.DrbgParameters;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.Security;

@Configuration
@EnableConfigurationProperties(CryptoProperties.class)
public class CryptoConfig {
    //PRNG baseado em hash (NIST SP 800-90A): Hash_DRBG com SHA-512 e 256 bits de seguranca
    public static final String DRBG_CONFIG = "Hash_DRBG,SHA-512,256,reseed_only";

    //Fonte unica de aleatoriedade: IVs do AES e sal das senhas
    @Bean
    public SecureRandom secureRandom() throws NoSuchAlgorithmException {
        Security.setProperty("securerandom.drbg.config", DRBG_CONFIG);
        return SecureRandom.getInstance("DRBG", DrbgParameters.instantiation(256,
                DrbgParameters.Capability.RESEED_ONLY, "inventory-management-ctp".getBytes(StandardCharsets.UTF_8)));
    }
}
