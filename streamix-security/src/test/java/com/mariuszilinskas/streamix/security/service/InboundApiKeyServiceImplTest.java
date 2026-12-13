package com.mariuszilinskas.streamix.security.service;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InboundApiKeyServiceImplTest {

    private static final String SERVICE_NAME = "gateway";
    private static final String VALID_KEY = "inbound-secret";

    private final SecurityProperties properties = new SecurityProperties(null, Map.of(SERVICE_NAME, VALID_KEY), null);
    private final InboundApiKeyServiceImpl service = new InboundApiKeyServiceImpl(properties);

    @Test
    void returnsTrueWhenKeyIsValid() {
        assertThat(service.isValidApiKey(SERVICE_NAME, VALID_KEY)).isTrue();
    }

    @Test
    void returnsFalseWhenKeyIsWrong() {
        assertThat(service.isValidApiKey(SERVICE_NAME, "wrong-key")).isFalse();
    }

    @Test
    void returnsFalseWhenServiceNameIsNotConfigured() {
        assertThat(service.isValidApiKey("unknown-service", VALID_KEY)).isFalse();
    }

    @Test
    void returnsFalseWhenServiceNameIsNull() {
        assertThat(service.isValidApiKey(null, VALID_KEY)).isFalse();
    }

    @Test
    void returnsFalseWhenServiceNameIsBlank() {
        assertThat(service.isValidApiKey("   ", VALID_KEY)).isFalse();
    }

    @Test
    void returnsFalseWhenProvidedKeyIsNull() {
        assertThat(service.isValidApiKey(SERVICE_NAME, null)).isFalse();
    }

    @Test
    void returnsFalseWhenProvidedKeyIsBlank() {
        assertThat(service.isValidApiKey(SERVICE_NAME, "   ")).isFalse();
    }

    @Test
    void returnsFalseWhenNoInboundKeysConfigured() {
        InboundApiKeyServiceImpl noKeysService = new InboundApiKeyServiceImpl(
                new SecurityProperties(null, null, null)
        );
        assertThat(noKeysService.isValidApiKey(SERVICE_NAME, VALID_KEY)).isFalse();
    }

}
