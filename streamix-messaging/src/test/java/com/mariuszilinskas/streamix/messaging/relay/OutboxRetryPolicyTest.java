package com.mariuszilinskas.streamix.messaging.relay;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OutboxRetryPolicyTest {

    private static final Instant FIXED_NOW = Instant.parse("2025-01-01T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
    private static final long BASE_BACKOFF_MS = 1_000L;
    private static final long MAX_BACKOFF_MS = 60_000L;

    private final OutboxRetryPolicy policy = new OutboxRetryPolicy(
            BASE_BACKOFF_MS, MAX_BACKOFF_MS, FIXED_CLOCK, () -> 1.0
    );

    @Test
    void now_returnsClockInstant() {
        assertThat(policy.now()).isEqualTo(FIXED_NOW);
    }

    @Test
    void calculateBackoffMs_firstAttempt_returnsBaseDelay() {
        long delay = policy.calculateBackoffMs(1);
        assertThat(delay).isEqualTo(BASE_BACKOFF_MS);
    }

    @Test
    void calculateBackoffMs_secondAttempt_doublesDelay() {
        long delay = policy.calculateBackoffMs(2);
        assertThat(delay).isEqualTo(2 * BASE_BACKOFF_MS);
    }

    @Test
    void calculateBackoffMs_largeAttempt_capsAtMaxBackoff() {
        long delay = policy.calculateBackoffMs(100);
        assertThat(delay).isEqualTo(MAX_BACKOFF_MS);
    }

    @Test
    void nextAttemptAt_addsCalculatedDelayToNow() {
        Instant next = policy.nextAttemptAt(1);
        assertThat(next).isEqualTo(FIXED_NOW.plusMillis(BASE_BACKOFF_MS));
    }

    @Test
    void nextAttemptAt_exponentialGrowth_stopsAtMaxBackoff() {
        Instant next1 = policy.nextAttemptAt(1);
        Instant next2 = policy.nextAttemptAt(2);
        Instant next7 = policy.nextAttemptAt(7);

        assertThat(next2).isAfter(next1);
        assertThat(next7).isEqualTo(FIXED_NOW.plusMillis(MAX_BACKOFF_MS));
    }

    @Test
    void constructor_throwsWhenBaseBackoffIsZero() {
        assertThatThrownBy(() -> new OutboxRetryPolicy(0L, MAX_BACKOFF_MS, FIXED_CLOCK, () -> 1.0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_throwsWhenMaxBackoffLessThanBase() {
        assertThatThrownBy(() -> new OutboxRetryPolicy(BASE_BACKOFF_MS, BASE_BACKOFF_MS - 1, FIXED_CLOCK, () -> 1.0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void calculateBackoffMs_throwsWhenAttemptCountIsZero() {
        assertThatThrownBy(() -> policy.calculateBackoffMs(0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void calculateBackoffMs_throwsWhenJitterIsOutOfRange() {
        OutboxRetryPolicy badJitter = new OutboxRetryPolicy(BASE_BACKOFF_MS, MAX_BACKOFF_MS, FIXED_CLOCK, () -> 2.0);
        assertThatThrownBy(() -> badJitter.calculateBackoffMs(1))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void calculateBackoffMs_throwsWhenJitterIsNaN() {
        OutboxRetryPolicy nanJitter = new OutboxRetryPolicy(BASE_BACKOFF_MS, MAX_BACKOFF_MS, FIXED_CLOCK, () -> Double.NaN);
        assertThatThrownBy(() -> nanJitter.calculateBackoffMs(1))
                .isInstanceOf(IllegalStateException.class);
    }

}
