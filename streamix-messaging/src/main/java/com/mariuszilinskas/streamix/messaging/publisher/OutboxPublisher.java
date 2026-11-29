package com.mariuszilinskas.streamix.messaging.publisher;

import com.mariuszilinskas.streamix.messaging.model.AbstractOutboxEvent;
import com.mariuszilinskas.streamix.messaging.model.OutboxDestination;

/**
 * Throwing signals failure; returning normally signals success.
 * Implementations must not update event state; the relay handles that.
 */
public interface OutboxPublisher {

    void publish(AbstractOutboxEvent event) throws Exception;

    boolean supports(OutboxDestination destination);

}
