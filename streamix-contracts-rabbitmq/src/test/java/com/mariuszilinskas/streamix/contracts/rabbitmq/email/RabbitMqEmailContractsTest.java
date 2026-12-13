package com.mariuszilinskas.streamix.contracts.rabbitmq.email;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RabbitMqEmailContractsTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldSerializeAndDeserializeVerificationEmailRequested() throws Exception {
        VerificationEmailRequested request = new VerificationEmailRequested(
                UUID.randomUUID(),
                "encrypted-first-name",
                "encrypted-email",
                "encrypted-verification-token"
        );

        JsonNode json = objectMapper.valueToTree(request);

        assertEquals(request.userId().toString(), json.get("userId").asText());
        assertEquals(request.firstName(), json.get("firstName").asText());
        assertEquals(request.email(), json.get("email").asText());
        assertEquals(
                request.verificationToken(),
                json.get("verificationToken").asText()
        );
        assertFalse(json.has("type"));

        VerificationEmailRequested result = objectMapper.treeToValue(
                json,
                VerificationEmailRequested.class
        );

        assertEquals(request, result);
    }

    @Test
    void shouldSerializeAndDeserializeWelcomeEmailRequested() throws Exception {
        WelcomeEmailRequested request = new WelcomeEmailRequested(
                UUID.randomUUID(),
                "encrypted-first-name",
                "encrypted-email"
        );

        JsonNode json = objectMapper.valueToTree(request);

        assertEquals(request.userId().toString(), json.get("userId").asText());
        assertEquals(request.firstName(), json.get("firstName").asText());
        assertEquals(request.email(), json.get("email").asText());
        assertEquals(3, json.size());
        assertFalse(json.has("type"));

        WelcomeEmailRequested result = objectMapper.treeToValue(
                json,
                WelcomeEmailRequested.class
        );

        assertEquals(request, result);
    }

    @Test
    void shouldSerializeAndDeserializePasswordResetEmailRequested() throws Exception {
        PasswordResetEmailRequested request = new PasswordResetEmailRequested(
                UUID.randomUUID(),
                "encrypted-first-name",
                "encrypted-email",
                "encrypted-reset-token"
        );

        JsonNode json = objectMapper.valueToTree(request);

        assertEquals(request.userId().toString(), json.get("userId").asText());
        assertEquals(request.firstName(), json.get("firstName").asText());
        assertEquals(request.email(), json.get("email").asText());
        assertEquals(request.resetToken(), json.get("resetToken").asText());
        assertFalse(json.has("type"));

        PasswordResetEmailRequested result = objectMapper.treeToValue(
                json,
                PasswordResetEmailRequested.class
        );

        assertEquals(request, result);
    }

}
