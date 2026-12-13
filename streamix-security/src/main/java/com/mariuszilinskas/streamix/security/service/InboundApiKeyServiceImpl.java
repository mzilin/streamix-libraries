package com.mariuszilinskas.streamix.security.service;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import lombok.RequiredArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

@RequiredArgsConstructor
public class InboundApiKeyServiceImpl implements InboundApiKeyService {

    private final SecurityProperties securityProperties;

    @Override
    public boolean isValidApiKey(String callerServiceName, String providedKey) {
        if (callerServiceName == null || callerServiceName.isBlank()) {
            return false;
        }

        if (providedKey == null || providedKey.isBlank()) {
            return false;
        }

        String expectedKey = securityProperties.inboundKeys().get(callerServiceName);
        if (expectedKey == null || expectedKey.isBlank()) {
            return false;
        }

        byte[] expectedBytes = expectedKey.getBytes(StandardCharsets.UTF_8);
        byte[] providedBytes = providedKey.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(expectedBytes, providedBytes);
    }

}
