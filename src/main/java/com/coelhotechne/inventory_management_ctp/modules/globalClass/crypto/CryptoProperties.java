package com.coelhotechne.inventory_management_ctp.modules.globalClass.crypto;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security.crypto")
public record CryptoProperties(String dataKey, String indexKey) {
}
