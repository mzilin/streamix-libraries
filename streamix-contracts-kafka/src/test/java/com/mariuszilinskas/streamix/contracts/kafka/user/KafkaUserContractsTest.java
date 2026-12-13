package com.mariuszilinskas.streamix.contracts.kafka.user;

import com.mariuszilinskas.streamix.contracts.kafka.UserDeleted;
import com.mariuszilinskas.streamix.contracts.kafka.UserDeletionRequested;
import com.mariuszilinskas.streamix.contracts.kafka.UserEmailVerified;
import com.mariuszilinskas.streamix.contracts.kafka.UserRegistered;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class KafkaUserContractsTest {

    @BeforeAll
    static void trustAvroPackage() {
        System.setProperty("org.apache.avro.SERIALIZABLE_PACKAGES", "com.mariuszilinskas.streamix.contracts.kafka.user");
    }

    private static final UUID EVENT_ID = UUID.randomUUID();
    private static final UUID USER_ID = UUID.randomUUID();
    private static final Instant OCCURRED_AT = Instant.now().truncatedTo(ChronoUnit.MILLIS);

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectSchemaForUserRegistered() {
        List<String> fields = UserRegistered.SCHEMA$.getFields()
                .stream()
                .map(org.apache.avro.Schema.Field::name)
                .toList();

        assertEquals(List.of("eventId", "eventVersion", "occurredAt", "userId", "email", "firstName", "lastName", "country"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeUserRegistered() throws Exception {
        UserRegistered event = UserRegistered.newBuilder()
                .setEventId(EVENT_ID)
                .setEventVersion("1.0")
                .setOccurredAt(OCCURRED_AT)
                .setUserId(USER_ID)
                .setEmail("john.doe@example.com")
                .setFirstName("John")
                .setLastName("Doe")
                .setCountry("US")
                .build();

        UserRegistered result = UserRegistered.fromByteBuffer(event.toByteBuffer());

        assertEquals(EVENT_ID, result.getEventId());
        assertEquals("1.0", result.getEventVersion());
        assertEquals(OCCURRED_AT, result.getOccurredAt());
        assertEquals(USER_ID, result.getUserId());
        assertEquals("john.doe@example.com", result.getEmail());
        assertEquals("John", result.getFirstName());
        assertEquals("Doe", result.getLastName());
        assertEquals("US", result.getCountry());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectSchemaForUserEmailVerified() {
        List<String> fields = UserEmailVerified.SCHEMA$.getFields()
                .stream()
                .map(org.apache.avro.Schema.Field::name)
                .toList();

        assertEquals(List.of("eventId", "eventVersion", "occurredAt", "userId", "email"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeUserEmailVerified() throws Exception {
        UserEmailVerified event = UserEmailVerified.newBuilder()
                .setEventId(EVENT_ID)
                .setEventVersion("1.0")
                .setOccurredAt(OCCURRED_AT)
                .setUserId(USER_ID)
                .setEmail("john.doe@example.com")
                .build();

        UserEmailVerified result = UserEmailVerified.fromByteBuffer(event.toByteBuffer());

        assertEquals(EVENT_ID, result.getEventId());
        assertEquals("1.0", result.getEventVersion());
        assertEquals(OCCURRED_AT, result.getOccurredAt());
        assertEquals(USER_ID, result.getUserId());
        assertEquals("john.doe@example.com", result.getEmail());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectSchemaForUserDeletionRequested() {
        List<String> fields = UserDeletionRequested.SCHEMA$.getFields()
                .stream()
                .map(org.apache.avro.Schema.Field::name)
                .toList();

        assertEquals(List.of("eventId", "eventVersion", "occurredAt", "userId"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeUserDeletionRequested() throws Exception {
        UserDeletionRequested event = UserDeletionRequested.newBuilder()
                .setEventId(EVENT_ID)
                .setEventVersion("1.0")
                .setOccurredAt(OCCURRED_AT)
                .setUserId(USER_ID)
                .build();

        UserDeletionRequested result = UserDeletionRequested.fromByteBuffer(event.toByteBuffer());

        assertEquals(EVENT_ID, result.getEventId());
        assertEquals("1.0", result.getEventVersion());
        assertEquals(OCCURRED_AT, result.getOccurredAt());
        assertEquals(USER_ID, result.getUserId());
    }

    // -------------------------------------------------------------------------------------

    @Test
    void shouldHaveCorrectSchemaForUserDeleted() {
        List<String> fields = UserDeleted.SCHEMA$.getFields()
                .stream()
                .map(org.apache.avro.Schema.Field::name)
                .toList();

        assertEquals(List.of("eventId", "eventVersion", "occurredAt", "userId"), fields);
    }

    @Test
    void shouldSerializeAndDeserializeUserDeleted() throws Exception {
        UserDeleted event = UserDeleted.newBuilder()
                .setEventId(EVENT_ID)
                .setEventVersion("1.0")
                .setOccurredAt(OCCURRED_AT)
                .setUserId(USER_ID)
                .build();

        UserDeleted result = UserDeleted.fromByteBuffer(event.toByteBuffer());

        assertEquals(EVENT_ID, result.getEventId());
        assertEquals("1.0", result.getEventVersion());
        assertEquals(OCCURRED_AT, result.getOccurredAt());
        assertEquals(USER_ID, result.getUserId());
    }

}
