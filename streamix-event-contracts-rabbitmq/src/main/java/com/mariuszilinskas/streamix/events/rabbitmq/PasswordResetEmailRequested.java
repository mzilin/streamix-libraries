package com.mariuszilinskas.streamix.events.rabbitmq;

import java.util.UUID;

public record PasswordResetEmailRequested(
        UUID userId,
        String firstName,
        String email,
        String resetToken
) implements PlatformEmail {}
