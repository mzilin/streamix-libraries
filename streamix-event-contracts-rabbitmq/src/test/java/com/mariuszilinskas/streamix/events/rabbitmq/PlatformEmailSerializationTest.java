package com.mariuszilinskas.streamix.events.rabbitmq;

import com.fasterxml.jackson.databind.exc.InvalidTypeIdException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlatformEmailSerializationTest {

    private final ObjectMapper mapper = new ObjectMapper();
    private final UUID userId = UUID.randomUUID();

    @Test
    void serialiseVerifyEmail_containsTypeVerifyEmail() throws Exception {
        var request = new VerificationEmailRequested(userId, "Alice", "alice@example.com", "tok123");
        String json = mapper.writeValueAsString(request);
        assertTrue(json.contains("\"type\":\"verifyEmail\""), "Expected type:verifyEmail in: " + json);
    }

    @Test
    void serialiseWelcomeEmail_containsTypeWelcomeEmail() throws Exception {
        var request = new WelcomeEmailRequested(userId, "Alice", "alice@example.com");
        String json = mapper.writeValueAsString(request);
        assertTrue(json.contains("\"type\":\"welcomeEmail\""), "Expected type:welcomeEmail in: " + json);
    }

    @Test
    void serialiseResetPasswordEmail_containsTypeResetPasswordEmail() throws Exception {
        var request = new PasswordResetEmailRequested(userId, "Alice", "alice@example.com", "reset123");
        String json = mapper.writeValueAsString(request);
        assertTrue(json.contains("\"type\":\"resetPasswordEmail\""), "Expected type:resetPasswordEmail in: " + json);
    }

    @Test
    void deserializeVerifyJson_producesVerifyEmail() throws Exception {
        String json = "{\"type\":\"verifyEmail\",\"userId\":\"" + userId
                + "\",\"firstName\":\"Alice\",\"email\":\"alice@example.com\",\"verificationToken\":\"tok123\"}";
        PlatformEmail result = mapper.readValue(json, PlatformEmail.class);
        assertInstanceOf(VerificationEmailRequested.class, result);
    }

    @Test
    void deserializeWelcomeJson_producesWelcomeEmail() throws Exception {
        String json = "{\"type\":\"welcomeEmail\",\"userId\":\"" + userId
                + "\",\"firstName\":\"Alice\",\"email\":\"alice@example.com\"}";
        PlatformEmail result = mapper.readValue(json, PlatformEmail.class);
        assertInstanceOf(WelcomeEmailRequested.class, result);
    }

    @Test
    void deserializeResetJson_producesResetPasswordEmail() throws Exception {
        String json = "{\"type\":\"resetPasswordEmail\",\"userId\":\"" + userId
                + "\",\"firstName\":\"Alice\",\"email\":\"alice@example.com\",\"resetToken\":\"reset123\"}";
        PlatformEmail result = mapper.readValue(json, PlatformEmail.class);
        assertInstanceOf(PasswordResetEmailRequested.class, result);
    }

    @Test
    void deserializeUnknownType_throwsInvalidTypeIdException() {
        String json = "{\"type\":\"unknown\",\"userId\":\"" + userId + "\",\"firstName\":\"Alice\",\"email\":\"alice@example.com\"}";
        assertThrows(InvalidTypeIdException.class, () -> mapper.readValue(json, PlatformEmail.class));
    }

}
