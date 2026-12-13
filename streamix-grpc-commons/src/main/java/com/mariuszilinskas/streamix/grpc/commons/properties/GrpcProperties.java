package com.mariuszilinskas.streamix.grpc.commons.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "streamix.grpc")
public record GrpcProperties(@DefaultValue("5000") long deadlineMs) {}
