package com.mailrelay.queue;

import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class QueuePublisher {
    private final RabbitTemplate rabbitTemplate;

    public QueuePublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(QueuedEmail email) {
        Message message =
                MessageBuilder.withBody(email.data())
                        .setHeader("sender", email.sender())
                        .setHeader("destination", email.destination())
                        .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                        .build();

        CorrelationData correlation = new CorrelationData(UUID.randomUUID().toString());

        rabbitTemplate.send("", QueueConfiguration.DELIVERY_QUEUE, message, correlation);

        try {
            CorrelationData.Confirm confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);

            if (!confirm.ack()) throw new IllegalStateException("RabbitMQ rejected the message");

            if (correlation.getReturned() != null)
                throw new IllegalStateException("Message could not be routed");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Publishing interrupted", e);
        } catch (ExecutionException | TimeoutException e) {
            throw new IllegalStateException("Publishing confirmation failed", e);
        }
    }
}
