package com.mariuszilinskas.streamix.contracts.rabbitmq.email;

import java.util.UUID;

public record WelcomeEmailRequested(
        UUID userId,
        String firstName,
        String email
) {}
