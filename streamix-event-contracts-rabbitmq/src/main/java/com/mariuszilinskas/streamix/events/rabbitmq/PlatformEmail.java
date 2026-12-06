package com.mariuszilinskas.streamix.events.rabbitmq;

import java.util.UUID;

public interface PlatformEmail {
    UUID userId();
    String firstName();
    String email();
}
