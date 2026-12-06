package com.mariuszilinskas.streamix.events.rabbitmq;

import java.util.UUID;

public record VerificationEmailRequested(
        UUID userId,
        String firstName,
        String email,
        String verificationToken
) implements PlatformEmail {}
