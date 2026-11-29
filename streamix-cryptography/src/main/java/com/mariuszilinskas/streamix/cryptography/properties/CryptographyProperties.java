package com.mariuszilinskas.streamix.cryptography.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "streamix.cryptography")
public record CryptographyProperties(
        String provider,
        String encryptionKey,
        String hmacKey,
        String kmsKeyId,
        String awsRegion
) {}
