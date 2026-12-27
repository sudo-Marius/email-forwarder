package com.mailrelay.queue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Queue;

public class QueueConfigurationTest {

    @Test
    void shouldCreateDurableDeliveryQueue() {
        Queue queue = new QueueConfiguration().deliveryQueue();

        assertEquals("mailrelay.delivery", queue.getName());
        assertTrue(queue.isDurable());
        assertFalse(queue.isExclusive());
        assertFalse(queue.isAutoDelete());
        assertEquals("quorum", queue.getArguments().get("x-queue-type"));
    }

    @Test
    void shouldCreateDurableDeadLetterQueue() {
        Queue queue = new QueueConfiguration().deadLetterQueue();

        assertEquals("mailrelay.delivery.failed", queue.getName());
        assertTrue(queue.isDurable());
        assertFalse(queue.isExclusive());
        assertFalse(queue.isAutoDelete());
    }
}
