package com.mariuszilinskas.streamix.grpc.commons.config;

import com.mariuszilinskas.streamix.grpc.commons.properties.GrpcProperties;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@AutoConfiguration
@EnableConfigurationProperties(GrpcProperties.class)
public class GrpcCommonsAutoConfiguration {}
