package com.mariuszilinskas.streamix.events.rabbitmq;

import java.util.UUID;

public record WelcomeEmailRequested(
        UUID userId,
        String firstName,
        String email
) implements PlatformEmail {}
