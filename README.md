# Streamix – Shared Libraries

![Build](https://img.shields.io/github/actions/workflow/status/mzilin/streamix-libraries/build.yml?label=Build&logo=github&logoColor=white&style=flat)
![Coverage](https://img.shields.io/codecov/c/github/mzilin/streamix-libraries?label=Coverage&logo=codecov&logoColor=white&style=flat)
![Status](https://img.shields.io/badge/status-complete-brightgreen?label=Status)


This repository contains shared Java libraries used across all **Streamix** (Video Streaming Platform) microservices. Each library is published as a standalone Maven artifact to Maven Local (for local development), GitHub Packages, or AWS CodeArtifact (for CI/CD and shared environments).

For a complete system overview and links to all microservices, please refer to the [Microservices Hub Repository](https://github.com/mzilin/streamix-microservices-hub).


## Table of Contents

* [Introduction](#introduction)
* [Technology Stack](#technology-stack)
* [Packages](#packages)
  * [streamix-contracts-grpc](#streamix-contracts-grpc)
  * [streamix-contracts-kafka](#streamix-contracts-kafka)
  * [streamix-contracts-rabbitmq](#streamix-contracts-rabbitmq)
  * [streamix-cryptography](#streamix-cryptography)
  * [streamix-data-masking](#streamix-data-masking)
  * [streamix-grpc-commons](#streamix-grpc-commons)
  * [streamix-messaging-core](#streamix-messaging-core)
  * [streamix-messaging-kafka](#streamix-messaging-kafka)
  * [streamix-messaging-rabbitmq](#streamix-messaging-rabbitmq)
  * [streamix-observability](#streamix-observability)
  * [streamix-security](#streamix-security)
  * [streamix-web-commons](#streamix-web-commons)
* [Publishing Packages](#publishing-packages)
  * [Publish to Maven Local](#publish-to-maven-local)
  * [Publish to GitHub Packages](#publish-to-github-packages)
  * [Publish to AWS CodeArtifact](#publish-to-aws-codeartifact)
* [Testing](#testing)
* [License](#license)
* [Contact](#contact)


## Introduction

The **Streamix Platform** repository is a multi-module Gradle project that houses reusable shared libraries for the Streamix microservices ecosystem. Rather than duplicating cross-cutting concerns in every service, these libraries are published as versioned Maven artifacts and consumed as standard dependencies.

Each library is independently usable — services only include the modules they need.


## Technology Stack

- **Java** `21`: LTS version with enhanced performance and modern language features.
- **Spring Boot** `4.1.0`: Rapid development framework for standalone, production-ready Java apps.
- **Gradle** `9.5.1`: Powerful build tool with fast incremental builds and dependency management.
- **Maven Publish Plugin**: Packages and publishes each library as a Maven artifact.
- **GitHub Packages**: Hosts published artifacts for shared access across services and CI/CD pipelines.
- **AWS CodeArtifact**: Alternative artifact registry for AWS-native CI/CD environments.


## Packages

### streamix-contracts-grpc

Shared library that provides Proto-generated gRPC service stubs and message types for all inter-service gRPC calls in the Streamix platform. Services import this library to get type-safe request and response classes — no local proto duplication, no drift between callers and servers.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-contracts-grpc'
```

No auto-configuration. The library exposes generated Java classes only; channel and stub wiring is the service's responsibility.

#### Services

| Service               | RPC Methods                                                     | Server                    | Callers                                           |
|-----------------------|-----------------------------------------------------------------|---------------------------|---------------------------------------------------|
| `UserService`         | `GetAuthDetailsByEmail`, `GetAuthDetailsByUserId`, `GetUser`    | `streamix-users-account`  | `streamix-auth-identity`, `streamix-auth-session` |
| `RegistrationService` | `RegisterUser`                                                  | `streamix-users-account`  | `streamix-auth-identity`                          |
| `PasswordService`     | `VerifyPassword`                                                | `streamix-auth-identity`  | `streamix-users-account`                          |
| `TokenService`        | `IssueTokens`                                                   | `streamix-auth-session`   | `streamix-auth-identity`                          |

Shared enum types (`UserRole`, `UserAuthority`, `UserStatus`) are defined in `com.mariuszilinskas.streamix.contracts.grpc.common` and imported by any service-level message that references them.

#### Usage

Use the generated builder API to construct requests and parse responses:

```java
IssueTokensRequest request = IssueTokensRequest.newBuilder()
        .setUserId(userId.toString())
        .addRoles(UserRole.USER_ROLE_USER)
        .addAuthorities(UserAuthority.USER_AUTHORITY_MANAGE_SETTINGS)
        .setStatus(UserStatus.USER_STATUS_ACTIVE)
        .build();
```

---

### streamix-contracts-kafka

Shared library that provides Avro-generated event contract classes for all Kafka topics in the Streamix platform. Services produce and consume these types directly — no local schema duplication, no drift between producers and consumers.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-contracts-kafka'
```

No auto-configuration. The library exposes generated Java classes only; wiring is the service's responsibility.

#### Events

| Class                        | Published by          | Fields                                                    |
|------------------------------|-----------------------|-----------------------------------------------------------|
| `UserRegistered`        | `streamix-auth-identity`     | `eventId`, `eventVersion`, `occurredAt`, `userId`, `email`, `firstName`, `lastName`, `country` |
| `UserEmailyVerified`  | `streamix-auth-identity`     | `eventId`, `eventVersion`, `occurredAt`, `userId`, `email` |
| `UserDeletionRequested` | `streamix-auth-identity`     | `eventId`, `eventVersion`, `occurredAt`, `userId`         |
| `UserDeleted`           | `streamix-users-account`     | `eventId`, `eventVersion`, `occurredAt`, `userId`         |

All events share the same envelope fields (`eventId` UUID, `eventVersion` string, `occurredAt` timestamp-millis) and are defined as Avro schemas (`.avsc`) under `src/main/avro/`. Java classes are generated at build time by the [Avro Gradle plugin](https://github.com/davidmc24/gradle-avro-plugin).

#### Usage

Use the generated classes directly when building or consuming Kafka messages:

```java
UserRegistered event = UserRegistered.newBuilder()
        .setEventId(UUID.randomUUID().toString())
        .setEventVersion("1.0")
        .setOccurredAt(Instant.now().toEpochMilli())
        .setUserId(user.getId().toString())
        .setEmail(user.getEmail())
        .setFirstName(user.getFirstName())
        .setLastName(user.getLastName())
        .setCountry(user.getCountry())
        .build();
```

---

### streamix-contracts-rabbitmq

Shared library that provides typed Java record classes for all RabbitMQ messages in the Streamix platform. Services produce and consume these types directly — no local message duplication, no drift between producers and consumers.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-contracts-rabbitmq'
```

No auto-configuration. The library exposes Java records only; exchange, queue, and binding configuration is the service's responsibility.

#### Messages

| Class                        | Published by              | Fields                                                              |
|------------------------------|---------------------------|---------------------------------------------------------------------|
| `WelcomeEmailRequested`      | `streamix-auth-identity`  | `userId`, `firstName`, `email`                                      |
| `VerificationEmailRequested` | `streamix-auth-identity`  | `userId`, `firstName`, `email`, `verificationToken`                 |
| `PasswordResetEmailRequested`| `streamix-auth-identity`  | `userId`, `firstName`, `email`, `resetToken`                        |

All messages are plain Java records serialized via Jackson JSON. No schema definition files — the record structure is the contract.

#### Usage

Construct the record and pass it to your outbox service or `RabbitTemplate`:

```java
VerificationEmailRequested message = new VerificationEmailRequested(
        user.getId(),
        user.getFirstName(),
        user.getEmail(),
        verificationToken
);
```

---

### streamix-cryptography

Shared library that provides AES-GCM field-level encryption for sensitive data stored in databases, with support for a local symmetric key or AWS KMS as the key provider.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-cryptography'
```

No `@EnableXxx` annotation is required. The correct implementation is registered automatically based on the `cryptography.provider` property.

#### What activates automatically

| `cryptography.provider` | Implementation registered                                     |
|-------------------------|---------------------------------------------------------------|
| `local`                 | `LocalKeyFieldEncryptionServiceImpl` — AES/GCM with a local Base64-encoded key |
| `kms`                   | `KmsFieldEncryptionServiceImpl` — delegates encrypt/decrypt to AWS KMS          |

#### Configuration

**Local provider** (`application.yml`):
```yaml
cryptography:
  provider: local
  encryption-key: <base64-encoded-key>   # 128, 192, or 256-bit AES key
```

**KMS provider** (`application.yml`):
```yaml
cryptography:
  provider: kms
  kms-key-id: <aws-kms-key-id>
  aws-region: <aws-region>
```

#### Usage

Inject `FieldEncryptionService` and call `encrypt` / `decrypt`:

```java
@Service
public class UserService {

    private final FieldEncryptionService encryption;

    public UserService(FieldEncryptionService encryption) {
        this.encryption = encryption;
    }

    public void saveUser(User user) {
        user.setEmail(encryption.encrypt(user.getEmail()));
        userRepository.save(user);
    }

    public String getEmail(User user) {
        return encryption.decrypt(user.getEmail());
    }
}
```

#### Overriding a bean

All beans are guarded with `@ConditionalOnMissingBean`. Register your own `FieldEncryptionService` bean to disable the default and provide a custom implementation.

---

### streamix-data-masking

Shared library that provides PII-safe masking for use in logs and audit trails. Exposes a single `MaskingService` bean with well-defined masking strategies, and a `Loggable` interface that lets DTOs define their own safe log representation.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-data-masking'
```

No `@EnableXxx` annotation is required. `MaskingService` is registered automatically on startup.

#### Masking strategies

| Strategy  | Rule                                                        | Example                                     |
|-----------|-------------------------------------------------------------|---------------------------------------------|
| `FULL`    | Replace every character with `*`                            | `hello` → `*****`                           |
| `PARTIAL` | Keep first and last character, mask the middle              | `hello` → `h***o`; `he` → `h*`             |
| `EMAIL`   | Per dot-delimited segment: keep first char, mask the rest   | `lmarie.ali@gmail.com` → `l*****.a**@g****.c**` |

#### Usage

Inject `MaskingService` and call the appropriate method directly:

```java
logger.info("Registering user: {}", maskingService.maskEmail(email));
logger.info("Card: {}", maskingService.maskPartial(cardNumber));
```

Or implement `Loggable` on a DTO to encapsulate the masking logic:

```java
public record CreateUserRequest(String email, String phone) implements Loggable {

    @Override
    public Object getLoggable() {
        return new Log(
                Masking.maskEmail(email),
                Masking.maskPartial(phone)
        );
    }

    private record Log(String email, String phone) {}
}

// in a service:
logger.info("Received: {}", request.getLoggable());
```

#### Overriding a bean

The default `MaskingServiceImpl` bean is guarded with `@ConditionalOnMissingBean`. Register your own `MaskingService` bean to replace it.

---

### streamix-grpc-commons

Shared library that provides gRPC API key interceptors for service-to-service authentication. Services explicitly wire these interceptors per channel — there is no auto-configuration.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-grpc-commons'
```

No `@EnableXxx` annotation is required. Interceptors are plain classes that services instantiate and register explicitly in their own `@Configuration`.

#### What it provides

| Class                                | Type                 | Purpose                                                                   |
|--------------------------------------|----------------------|---------------------------------------------------------------------------|
| `GrpcApiKeyClientInterceptor`        | `ClientInterceptor`  | Attaches `x-service-name` and `x-api-key` metadata to every outbound call |
| `GrpcApiKeyServerInterceptor`        | `ServerInterceptor`  | Validates `x-service-name` and `x-api-key` on every inbound call          |
| `DiscoveryClientNameResolverProvider`| `NameResolverProvider` | Resolves `discovery:///service-name` channel targets via `DiscoveryClient` |

Metadata key names are taken from `Headers.SERVICE_NAME_HEADER` and `Headers.API_KEY_HEADER` (from `streamix-web-commons`), keeping them consistent with the HTTP layer.

#### Configuration

Uses the same `streamix.security` block as `streamix-security`:

```yaml
streamix:
  security:
    service-name: my-service
    inbound-keys:
      calling-service: ${CALLING_SERVICE_API_KEY}
    outbound-keys:
      target-service: ${MY_SERVICE_TO_TARGET_SERVICE_API_KEY}
```

Each key in `inbound-keys` names a caller permitted to reach this service. Each key in `outbound-keys` names a downstream service this service calls via gRPC.

#### Interceptor usage

**1. Register the server interceptor as a `@Bean`.** Spring Boot auto-detects all `ServerInterceptor` beans and applies them globally:

```java
@Bean
public GrpcApiKeyServerInterceptor grpcApiKeyServerInterceptor() {
    return new GrpcApiKeyServerInterceptor(inboundApiKeyService);
}
```

**2. Register a `GrpcChannelBuilderCustomizer` for each outbound gRPC channel**, adding the client interceptor after the observability interceptor:

```java
@Bean
GrpcChannelBuilderCustomizer<?> targetServiceChannelCustomizer() {
    var security = new GrpcApiKeyClientInterceptor("target-service", securityProperties, outboundApiKeyService);
    return GrpcChannelBuilderCustomizer.matching("target-service",
            builder -> builder.intercept(observabilityInterceptor, security));
}
```

The channel name passed to `matching()` must match the key under `spring.grpc.client.channel` in `application.yml`.

#### Interceptor ordering

| Layer  | Order            | Interceptors (outermost → innermost) |
|--------|------------------|--------------------------------------|
| Client | left → right     | observability → security             |
| Server | `@Order(1)` wins | security first, then observability   |

`GrpcApiKeyServerInterceptor` carries `@Order(1)` so unauthenticated requests are rejected before any trace data is emitted.

#### Discovery resolver

`DiscoveryClientNameResolverProvider` is registered automatically via Spring Boot auto-configuration whenever `DiscoveryClient` (from `spring-cloud-commons`) is on the classpath. No explicit wiring is required.

The provider registers with gRPC at **priority 10** (above all gRPC built-ins), making `discovery` the default scheme. This means bare channel names resolve automatically — no explicit `target:` property is needed:

```yaml
spring:
  grpc:
    client:
      channel:
        users-account: {}   # channel name is the Eureka service ID (spring.application.name)
```

The resolver reads the gRPC port from the `gRPC_port` Eureka instance metadata key. Register it in each service's `application.yml`:

```yaml
eureka:
  instance:
    metadata-map:
      gRPC_port: ${spring.grpc.server.port}
```

If `gRPC_port` is absent the instance's registered HTTP port is used as fallback.

Channels that still need a static address can override per-channel with an explicit scheme:

```yaml
spring:
  grpc:
    client:
      channel:
        some-external-service:
          target: static://10.0.0.1:9090
```

---

### streamix-messaging-core

Transport-agnostic foundation for the **Transactional Outbox Pattern**. Provides the shared event model, repository contract, relay engine, retry policy, and metrics. Services do not depend on this module directly — they depend on one or both of the transport modules below, which expose all core types transitively.

#### What activates automatically

| Classpath contains                     | What gets registered              |
|----------------------------------------|-----------------------------------|
| Always (auto-configuration is present) | `OutboxRetryPolicy`, `Clock`      |
| `micrometer-core` + `MeterRegistry` bean | `OutboxMetrics`                 |

> `OutboxRelayTemplate` is **not** auto-registered. Each service must instantiate and schedule it manually.

#### Setup

#### Database migration

Before defining your event entity, create the `outbox_events` table. Copy this Flyway migration file into your service:

```sql
-- File: src/main/resources/db/migration/V<n>__create_outbox_tables_and_indexes.sql

SET search_path TO <your_service_schema>;  -- replace with your service schema

CREATE TABLE outbox_events (
    id              UUID         NOT NULL DEFAULT gen_random_uuid(),
    aggregate_id    UUID         NOT NULL,
    event_type      VARCHAR(150) NOT NULL,
    destination     VARCHAR(20)  NOT NULL,
    topic           VARCHAR(255),
    routing_key     VARCHAR(255),
    exchange_name   VARCHAR(255),
    payload_bytes   BYTEA,
    payload_json    JSONB,
    schema_id       INTEGER,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    published_at    TIMESTAMPTZ,
    attempts        INTEGER      NOT NULL DEFAULT 0,
    next_attempt_at TIMESTAMPTZ,
    failed_at       TIMESTAMPTZ,
    last_error      TEXT,
    claimed_by      VARCHAR(255),
    claimed_at      TIMESTAMPTZ,
    claim_token     UUID,

    CONSTRAINT pk_outbox_events PRIMARY KEY (id),
    CONSTRAINT ck_outbox_events_destination CHECK (destination IN ('KAFKA', 'RABBITMQ')),
    CONSTRAINT ck_outbox_events_attempts CHECK (attempts >= 0),
    CONSTRAINT ck_outbox_events_publication_state CHECK (published_at IS NULL OR failed_at IS NULL)
);

CREATE INDEX idx_outbox_events_pending
    ON outbox_events (next_attempt_at, created_at)
    WHERE published_at IS NULL AND failed_at IS NULL;

CREATE INDEX idx_outbox_events_aggregate_id ON outbox_events (aggregate_id);

CREATE INDEX idx_outbox_events_claimed_at ON outbox_events (claimed_at) WHERE claimed_at IS NOT NULL;
```

> Replace `<your_service_schema>` with your service's PostgreSQL schema name. The version number (`V<n>`) is chosen by the service. Additional columns or indexes can be added in a later migration without modifying this baseline.

**1. Define your event entity** by extending `AbstractOutboxEvent`:

```java
@Entity
@Table(name = "outbox_events", schema = "my_service")
public class OutboxEvent extends AbstractOutboxEvent {}
```

**2. Define your repository** by extending `OutboxEventRepositoryBase`:

```java
@Repository
public interface OutboxEventRepository extends OutboxEventRepositoryBase<OutboxEvent> {}
```

**3. Wire the relay** in a `@Configuration` class:

```java
@Configuration
@RequiredArgsConstructor
public class OutboxRelayConfig {

    private final OutboxEventRepository repository;
    private final List<OutboxPublisher> publishers;
    private final OutboxRelayProperties properties;
    private final OutboxRetryPolicy retryPolicy;
    private final TransactionTemplate transactionTemplate;
    private final ObjectProvider<OutboxMetrics> metricsProvider;

    @Bean
    public OutboxRelayTemplate<OutboxEvent> outboxRelayTemplate() {
        return new OutboxRelayTemplate<>(
            repository, publishers, properties,
            retryPolicy,
            transactionTemplate,
            metricsProvider.getIfAvailable()
        );
    }
}
```

**4. Schedule the relay** in a separate `@Component`:

```java
@Component
@RequiredArgsConstructor
public class OutboxRelayScheduler {

    private final OutboxRelayTemplate<OutboxEvent> outboxRelayTemplate;

    @Scheduled(fixedDelayString = "${streamix.outbox.relay.fixed-delay-ms}")
    public void relay() {
        outboxRelayTemplate.relay();
    }
}
```

#### Relay configuration

```yaml
streamix:
  outbox:
    relay:
      batch-size: 50          # events per relay() run (default: 50)
      max-attempts: 10        # retries before FAILED (default: 10)
      base-backoff-ms: 5000   # initial retry delay in ms (default: 5000)
      max-backoff-ms: 160000  # maximum retry delay in ms (default: 160000)
      lease-duration-ms: 30000
```

#### Delivery guarantee

Events are published with **at-least-once** delivery — consumers must be idempotent. Retries use exponential backoff with ±25% jitter. An event is marked `FAILED` after exhausting `max-attempts`.

#### Metrics (when Micrometer is present)

| Metric                    | Tags          |
|---------------------------|---------------|
| `outbox.events.published` | `destination` |
| `outbox.events.failed`    | `destination` |
| `outbox.events.retried`   | `destination` |
| `outbox.relay.duration`   | —             |

---

### streamix-messaging-kafka

Kafka-specific implementation of the outbox pattern. Depends on `streamix-messaging-core` and exposes all core types transitively.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-messaging-kafka'
```

No `@EnableXxx` annotation is required. Beans are registered automatically based on what is on the classpath.

#### What activates automatically

| Classpath contains                            | What gets registered    |
|-----------------------------------------------|-------------------------|
| `spring-kafka` + `KafkaProperties` bean       | `outboxKafkaTemplate`   |
| `spring-kafka` + `outboxKafkaTemplate` bean   | `KafkaOutboxPublisher`  |
| `spring-kafka` + `streamix.messaging.kafka.listener.enabled=true` | Kafka listener container factory with DLT error handler |

#### Setup

**Define your outbox service** by extending `KafkaOutboxService`:

```java
@Service
public class MyOutboxService extends KafkaOutboxService<OutboxEvent> {

    public MyOutboxService(OutboxEventRepository repository, ObjectMapper objectMapper,
                           KafkaAvroSerializer kafkaAvroSerializer, Clock clock) {
        super(repository, objectMapper, kafkaAvroSerializer, clock);
    }

    @Override
    protected OutboxEvent createKafkaEvent(UUID aggregateId, String eventType, String topic,
            byte[] payloadBytes, JsonNode payloadJson, Integer schemaId, Instant createdAt) {
        return new OutboxEvent(aggregateId, eventType, topic, payloadBytes, payloadJson, schemaId, createdAt);
    }
}
```

**Save events** from within a `@Transactional` method:

```java
myOutboxService.save(aggregateId, "UserRegistered", "user.registered", kafkaPayload);
```

> `KafkaOutboxService` uses `Propagation.MANDATORY` — it will throw if called outside an active transaction.

#### Configuration

```yaml
streamix:
  outbox:
    relay:
      kafka:
        publish-timeout-ms: 10000   # Kafka blocking send timeout in ms (default: 10000)
  messaging:
    kafka:
      listener:
        enabled: true               # enable DLT error handler and listener container factory
```

#### Overriding a bean

`outboxKafkaTemplate` and `KafkaOutboxPublisher` are guarded with `@ConditionalOnMissingBean`. Register your own bean of the same name or type to replace the default.

---

### streamix-messaging-rabbitmq

RabbitMQ-specific implementation of the outbox pattern. Depends on `streamix-messaging-core` and exposes all core types transitively.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-messaging-rabbitmq'
```

No `@EnableXxx` annotation is required. Beans are registered automatically based on what is on the classpath.

#### What activates automatically

| Classpath contains                                   | What gets registered          |
|------------------------------------------------------|-------------------------------|
| `spring-rabbit` + `ConnectionFactory` bean           | `outboxRabbitTemplate`        |
| `spring-rabbit` + `outboxRabbitTemplate` bean        | `RabbitMqOutboxPublisher`     |
| `spring-rabbit` + `streamix.messaging.rabbitmq.listener.enabled=true` | `JacksonJsonMessageConverter` |

#### Setup

**Define your outbox service** by extending `RabbitMqOutboxService`:

```java
@Service
public class MyOutboxService extends RabbitMqOutboxService<OutboxEvent> {

    public MyOutboxService(OutboxEventRepository repository, ObjectMapper objectMapper, Clock clock) {
        super(repository, objectMapper, clock);
    }

    @Override
    protected OutboxEvent createRabbitMqEvent(UUID aggregateId, String eventType,
            String exchangeName, String routingKey, JsonNode payload, Instant createdAt) {
        return new OutboxEvent(aggregateId, eventType, exchangeName, routingKey, payload, createdAt);
    }
}
```

**Save events** from within a `@Transactional` method:

```java
myOutboxService.save(aggregateId, "WelcomeEmailRequest", "my.exchange", "my.routing.key", rabbitPayload);
```

> `RabbitMqOutboxService` uses `Propagation.MANDATORY` — it will throw if called outside an active transaction.

#### Configuration

Enable publisher confirms in `application.yml`:

```yaml
spring:
  rabbitmq:
    publisher-confirm-type: correlated
    publisher-returns: true

streamix:
  outbox:
    relay:
      rabbitmq:
        confirm-timeout-ms: 5000    # broker ACK timeout in ms (default: 5000)
  messaging:
    rabbitmq:
      listener:
        enabled: true               # enable Jackson message converter for listeners
```

#### Overriding a bean

`outboxRabbitTemplate` and `RabbitMqOutboxPublisher` are guarded with `@ConditionalOnMissingBean`. Register your own bean of the same name or type to replace the default.

---

#### Using both Kafka and RabbitMQ

Add both transport artifacts and define two separate outbox services. Inject them independently — both participate in the same caller-managed database transaction.

```groovy
implementation 'com.mariuszilinskas.streamix:streamix-messaging-kafka'
implementation 'com.mariuszilinskas.streamix:streamix-messaging-rabbitmq'
```

```java
@Service
@RequiredArgsConstructor
public class MyBusinessService {

    private final MyKafkaOutboxService kafkaOutboxService;
    private final MyRabbitMqOutboxService rabbitMqOutboxService;

    @Transactional
    public void processOrder(Order order) {
        orderRepository.save(order);
        kafkaOutboxService.save(order.getId(), "OrderPlaced", "orders.topic", kafkaPayload);
        rabbitMqOutboxService.save(order.getId(), "OrderPlaced", "orders.exchange", "order.placed", rabbitPayload);
    }
}
```

---

### streamix-observability

Shared library that propagates `correlation_id` and `user_id` through MDC (Mapped Diagnostic Context) across all transport layers — HTTP, gRPC, RabbitMQ, Kafka, and async threads.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-observability'
```

No `@EnableXxx` annotation is required. Spring Boot auto-configuration activates each integration automatically based on what is on the classpath.

#### What activates automatically

| Classpath contains       | What gets registered                                                        |
|--------------------------|-----------------------------------------------------------------------------|
| `jakarta.servlet-api`    | `LoggingFilter` — sets MDC on every inbound HTTP request                    |
| `grpc-api`               | `GrpcServerInterceptor` + `GrpcClientInterceptor`                           |
| `spring-rabbit`          | `RabbitMqConsumerInterceptor` + `RabbitMqProducerPostProcessor`             |
| `spring-kafka`           | `KafkaConsumerInterceptor` + `KafkaProducerInterceptor`                     |
| `spring-core` (always)   | `MdcTaskDecorator`                                                          |

#### MDC keys set per request

| Key              | Source                                     |
|------------------|--------------------------------------------|
| `correlation_id` | `X-Correlation-Id` header / generated UUID |
| `user_id`        | `X-User-Id` header                         |
| `service`        | `spring.application.name`                  |
| `environment`    | `spring.profiles.active`                   |

Add to each service's `application.yml`:

```yaml
spring:
  application:
    name: my-service-name
  profiles:
    active: dev
```

#### Overriding a bean

All beans are guarded with `@ConditionalOnMissingBean`. Register your own bean of the same type to disable the default and provide a custom implementation.

---

### streamix-security

Shared library that enforces API key authentication for inbound requests and provides a service for attaching API keys to outbound requests across all Streamix microservices.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-security'
```

No `@EnableXxx` annotation is required. Both beans are registered automatically on startup.

#### What activates automatically

| Bean                      | Purpose                                                                        |
|---------------------------|--------------------------------------------------------------------------------|
| `ApiKeyFilter`            | Validates the `X-API-Key` header on every inbound HTTP request                 |
| `RoleAuthenticationFilter` | Reads `X-User-Id` and `X-User-Role` headers and sets the Spring Security context |
| `SecurityFilterChain`     | Configures stateless security with API key and role filters applied in order   |
| `OutboundApiKeyService`   | Attaches the correct `X-API-Key` header to outbound HTTP requests              |

#### Configuration

```yaml
security:
  inbound-keys:
    service-a: ${SERVICE_A_API_KEY}   # named inbound clients
  outbound-keys:
    service-b: ${SERVICE_B_API_KEY}   # named outbound services
```

Each key in `inbound-keys` represents a named caller (e.g. `gateway`). `ApiKeyFilter` accepts a request if its `X-API-Key` header value matches any configured inbound key. Requests with a missing or unrecognised key are rejected with `401 Unauthorized`.

#### Usage

Inject `OutboundApiKeyService` and use either method:

| Method                                      | Purpose                                           |
|---------------------------------------------|---------------------------------------------------|
| `apply(String serviceName, HttpHeaders headers)` | Looks up the key and sets the `X-API-Key` header |
| `getApiKey(String serviceName)`             | Returns the raw key for custom header handling    |

Both methods throw `IllegalStateException` if no key is configured for the given service name.

```java
@Service
public class UserServiceClient {

    private final RestClient restClient;
    private final OutboundApiKeyService apiKeyService;

    public UserServiceClient(RestClient restClient, OutboundApiKeyService apiKeyService) {
        this.restClient = restClient;
        this.apiKeyService = apiKeyService;
    }

    public UserResponse getUser(String userId) {
        return restClient.get()
                .uri("/users/{id}", userId)
                .headers(headers -> apiKeyService.apply("user-service", headers))
                .retrieve()
                .body(UserResponse.class);
    }
}
```

#### Overriding a bean

`ApiKeyFilter`, `RoleAuthenticationFilter`, and `SecurityFilterChain` are each guarded with `@ConditionalOnMissingBean` on their concrete type. The default `OutboundApiKeyService` implementation (`OutboundApiKeyServiceImpl`) is guarded with `@ConditionalOnMissingBean` on its concrete type. Register your own bean of the same type to replace any of the defaults.

---

### streamix-web-commons

Shared library that provides standardised HTTP error response DTOs, validation message constants, and utilities for consistent error handling across all Streamix microservices.

**Artifact:**
```groovy
implementation 'com.mariuszilinskas.streamix:streamix-web-commons'
```

#### What it provides

| Class / Constant       | Purpose                                                                          |
|------------------------|----------------------------------------------------------------------------------|
| `ErrorResponse`        | Standard HTTP error payload: `timestamp`, `status`, `error`, `message`           |
| `FieldErrorResponse`   | Extends `ErrorResponse` with a `fieldErrors` map for per-field validation errors |
| `ResponseConstants`    | Holds the shared `TIMESTAMP_FORMAT` constant (`"yyyy-MM-dd hh:mm:ss"`)           |
| `ValidationMessages`   | Shared validation message constants (blank, null, email, password rules, etc.)   |

#### Usage

Use `ErrorResponse` and `FieldErrorResponse` in global exception handlers (`@RestControllerAdvice`) to return consistent error payloads across all services:

```java
@ExceptionHandler(ResourceNotFoundException.class)
public ResponseEntity<ErrorResponse> handleNotFound(
        ResourceNotFoundException ex
) {
  var body = new ErrorResponse(
          ex.getMessage(),
          HttpStatus.NOT_FOUND.value(),
          "Not Found"
  );

  return ResponseEntity
          .status(HttpStatus.NOT_FOUND)
          .body(body);
}
```

For validation failures, use `FieldErrorResponse` to surface per-field errors:

```java
@ExceptionHandler(MethodArgumentNotValidException.class)
public ResponseEntity<FieldErrorResponse> handleValidation(
        MethodArgumentNotValidException ex
) {
  Map<String, String> fieldErrors = ex.getBindingResult()
          .getFieldErrors()
          .stream()
          .collect(Collectors.toMap(
                  FieldError::getField,
                  FieldError::getDefaultMessage
          ));

  var body = new FieldErrorResponse(
          fieldErrors,
          HttpStatus.BAD_REQUEST.value(),
          "Bad Request"
  );

  return ResponseEntity
          .status(HttpStatus.BAD_REQUEST)
          .body(body);
}
```

Use `ValidationMessages` constants in Bean Validation annotations to keep error messages consistent across services:

```java
@NotBlank(message = ValidationMessages.CANNOT_BE_BLANK)
@Email(message = ValidationMessages.INVALID_EMAIL)
private String email;

@Size(min = 8, max = 64, message = ValidationMessages.PASSWORD_INCORRECT_LENGTH)
@Pattern(regexp = ".*[a-z].*", message = ValidationMessages.PASSWORD_MISSING_LOWERCASE)
@Pattern(regexp = ".*[A-Z].*", message = ValidationMessages.PASSWORD_MISSING_UPPERCASE)
@Pattern(regexp = ".*\\d.*",   message = ValidationMessages.PASSWORD_MISSING_DIGIT)
@Pattern(regexp = ".*[^a-zA-Z0-9].*", message = ValidationMessages.PASSWORD_MISSING_SPECIAL)
private String password;
```

## Publishing Packages

All packages share the version defined in the root `build.gradle`:

```groovy
version = '1.0.1'
```

All packages are published together when running from the repository root, or individually by targeting a specific subproject.

---

### Publish to Maven Local

Maven Local publishes artifacts to `~/.m2/repository/` on your machine. It is used for local development and testing before pushing to a shared registry. Re-publishing overwrites the existing artifact at the same version — no version bump is needed during development.

**Publish all packages:**
```bash
./gradlew publishToMavenLocal
```

**Publish a single package:**
```bash
./gradlew :streamix-contracts-grpc:publishToMavenLocal
./gradlew :streamix-contracts-kafka:publishToMavenLocal
./gradlew :streamix-contracts-rabbitmq:publishToMavenLocal
./gradlew :streamix-cryptography:publishToMavenLocal
./gradlew :streamix-data-masking:publishToMavenLocal
./gradlew :streamix-grpc-commons:publishToMavenLocal
./gradlew :streamix-messaging-core:publishToMavenLocal
./gradlew :streamix-messaging-kafka:publishToMavenLocal
./gradlew :streamix-messaging-rabbitmq:publishToMavenLocal
./gradlew :streamix-observability:publishToMavenLocal
./gradlew :streamix-security:publishToMavenLocal
./gradlew :streamix-web-commons:publishToMavenLocal
```

To consume a locally published artifact in another service, add `mavenLocal()` to its `repositories` block:

```groovy
repositories {
  mavenLocal()
  mavenCentral()
}
```

> `mavenLocal()` should appear before `mavenCentral()` so Gradle resolves the local artifact first.

---

### Publish to GitHub Packages

GitHub Packages is used as the primary shared artifact registry. Publishing requires a GitHub personal access token with `write:packages` scope, provided as environment variables.

**1. Export credentials:**
```bash
export GITHUB_ACTOR=<your-github-username>
export GITHUB_TOKEN=<your-github-token>
```

**2. Publish all packages:**
```bash
./gradlew publishMavenJavaPublicationToGitHubPackagesRepository
```

**3. Publish a single package:**
```bash
./gradlew :streamix-contracts-grpc:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-contracts-kafka:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-contracts-rabbitmq:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-cryptography:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-data-masking:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-grpc-commons:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-messaging-core:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-messaging-kafka:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-messaging-rabbitmq:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-observability:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-security:publishMavenJavaPublicationToGitHubPackagesRepository
./gradlew :streamix-web-commons:publishMavenJavaPublicationToGitHubPackagesRepository
```

> The `GitHubPackages` repository is only registered when both `GITHUB_ACTOR` and `GITHUB_TOKEN` are present in the environment (or `.env` file).

**To consume from GitHub Packages in a microservice**, add the repository to that service's `build.gradle`:

```groovy
repositories {
  maven {
    url = uri('https://maven.pkg.github.com/mzilin/streamix-libraries')
    credentials {
      username = System.getenv("GITHUB_ACTOR") ?: ""
      password = System.getenv("GITHUB_TOKEN") ?: ""
    }
  }
  mavenCentral()
}
```

---

### Publish to AWS CodeArtifact

AWS CodeArtifact is used as the shared artifact registry for CI/CD pipelines and deployed environments. Publishing requires a valid CodeArtifact token and repository URL, provided as environment variables.

**1. Authenticate with CodeArtifact and export credentials:**
```bash
export CODE_ARTIFACT_URL=https://<domain>-<account-id>.d.codeartifact.<region>.amazonaws.com/maven/<repo>/
export CODE_ARTIFACT_TOKEN=$(aws codeartifact get-authorization-token \
    --domain <domain> \
    --domain-owner <account-id> \
    --query authorizationToken \
    --output text)
```

**2. Publish all packages:**
```bash
./gradlew publish
```

**3. Publish a single package:**
```bash
./gradlew :streamix-contracts-grpc:publish
./gradlew :streamix-contracts-kafka:publish
./gradlew :streamix-contracts-rabbitmq:publish
./gradlew :streamix-cryptography:publish
./gradlew :streamix-data-masking:publish
./gradlew :streamix-grpc-commons:publish
./gradlew :streamix-messaging-core:publish
./gradlew :streamix-messaging-kafka:publish
./gradlew :streamix-messaging-rabbitmq:publish
./gradlew :streamix-observability:publish
./gradlew :streamix-security:publish
./gradlew :streamix-web-commons:publish
```

> The `publish` task targets the `CodeArtifact` repository configured in `build.gradle`. It only runs if both `CODE_ARTIFACT_URL` and `CODE_ARTIFACT_TOKEN` are present in the environment.

**To consume from CodeArtifact in a microservice**, add the repository to that service's `build.gradle`:

```groovy
repositories {
  maven {
    url = uri(System.getenv("CODE_ARTIFACT_URL") ?: "")
    credentials {
      username = "aws"
      password = System.getenv("CODE_ARTIFACT_TOKEN") ?: ""
    }
  }
  mavenCentral()
}
```


## Testing

Each subproject has its own test suite. To run all tests:

```bash
./gradlew test
```

To run tests for a specific package:

```bash
./gradlew :streamix-contracts-grpc:test
./gradlew :streamix-contracts-kafka:test
./gradlew :streamix-contracts-rabbitmq:test
./gradlew :streamix-cryptography:test
./gradlew :streamix-data-masking:test
./gradlew :streamix-grpc-commons:test
./gradlew :streamix-messaging-core:test
./gradlew :streamix-messaging-kafka:test
./gradlew :streamix-messaging-rabbitmq:test
./gradlew :streamix-observability:test
./gradlew :streamix-security:test
./gradlew :streamix-web-commons:test
```

JaCoCo coverage reports are generated automatically after each test run at:
```
<subproject>/build/reports/jacoco/test/html/index.html
```


## License

This project is private and proprietary. Unauthorised copying, modification, distribution or use of this software, via any medium, is strictly prohibited without explicit written permission from the owner.


## Contact

For any questions or clarifications about the project, please [reach out](https://www.mariuszilinskas.com/contact) to the project owner.


------
###### © 2024–present Marius Zilinskas. All rights reserved.
