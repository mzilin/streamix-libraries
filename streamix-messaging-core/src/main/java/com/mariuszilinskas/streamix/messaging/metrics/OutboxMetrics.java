package com.mariuszilinskas.streamix.messaging.metrics;

import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;

public class OutboxMetrics {

    private static final String TAG_DESTINATION = "destination";

    private final MeterRegistry registry;

    public OutboxMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    public void recordPublished(OutboxDestination destination) {
        Counter.builder("outbox.events.published")
                .tag(TAG_DESTINATION, destination.name())
                .register(registry)
                .increment();
    }

    public void recordFailed(OutboxDestination destination) {
        Counter.builder("outbox.events.failed")
                .tag(TAG_DESTINATION, destination.name())
                .register(registry)
                .increment();
    }

    public void recordRetried(OutboxDestination destination) {
        Counter.builder("outbox.events.retried")
                .tag(TAG_DESTINATION, destination.name())
                .register(registry)
                .increment();
    }

    public Timer.Sample startRelayTimer() {
        return Timer.start(registry);
    }

    public void stopRelayTimer(Timer.Sample sample) {
        sample.stop(registry.timer("outbox.relay.duration"));
    }

}
