package com.mariuszilinskas.streamix.contracts.rabbitmq.email;

import java.util.UUID;

public record VerificationEmailRequested(
        UUID userId,
        String firstName,
        String email,
        String verificationToken
) {}
