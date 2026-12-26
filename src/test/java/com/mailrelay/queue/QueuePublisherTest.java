package com.mailrelay.queue;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class QueuePublisherTest {
    private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
    private final QueuePublisher publisher = new QueuePublisher(rabbitTemplate);

    private final QueuedEmail email =
            new QueuedEmail(
                    "amazon@example.com",
                    "personal@example.com",
                    "Subject: Test\r\n\r\nHello!".getBytes(StandardCharsets.UTF_8));

    @Test
    void shouldPublishPersistentEmail() {
        stubPublish(correlation ->
                correlation.getFuture().complete(new CorrelationData.Confirm(true, null)));

        publisher.publish(email);

        ArgumentCaptor<Message> captor = ArgumentCaptor.forClass(Message.class);

        verify(rabbitTemplate)
                .send(
                        eq(""),
                        eq("mailrelay.delivery"),
                        captor.capture(),
                        any(CorrelationData.class));

        Message message = captor.getValue();

        assertArrayEquals(email.data(), message.getBody());
        assertEquals(email.sender(), message.getMessageProperties().getHeader("sender"));
        assertEquals(email.destination(), message.getMessageProperties().getHeader("destination"));
        assertEquals(
                MessageDeliveryMode.PERSISTENT, message.getMessageProperties().getDeliveryMode());
    }

    @Test
    void shouldThrowWhenPublicationIsRejected() {
        stubPublish(correlation ->
                correlation.getFuture().complete(new CorrelationData.Confirm(false, "Rejected")));

        IllegalStateException exception =
                assertThrows(IllegalStateException.class, () -> publisher.publish(email));

        assertEquals("RabbitMQ rejected the message", exception.getMessage());
    }

    @Test
    void shouldThrowWhenMessageIsUnroutable() {
        stubPublish(correlation -> {
            correlation.setReturned(
                    new ReturnedMessage(
                            new Message(email.data()), 312, "NO_ROUTE", "", "mailrelay.delivery"));

            correlation.getFuture().complete(new CorrelationData.Confirm(true, null));
        });

        IllegalStateException exception =
                assertThrows(IllegalStateException.class, () -> publisher.publish(email));

        assertEquals("Message could not be routed", exception.getMessage());
    }

    @Test
    void shouldThrowWhenConfirmationTimesOut() {
        IllegalStateException exception =
                assertThrows(IllegalStateException.class, () -> publisher.publish(email));

        assertInstanceOf(TimeoutException.class, exception.getCause());
    }

    @Test
    void shouldThrowWhenConfirmationFails() {
        stubPublish(correlation ->
                correlation
                        .getFuture()
                        .completeExceptionally(new RuntimeException("Connection lost")));

        IllegalStateException exception =
                assertThrows(IllegalStateException.class, () -> publisher.publish(email));

        assertInstanceOf(ExecutionException.class, exception.getCause());
    }

    @Test
    void shouldRestoreInterruptStatusWhenInterrupted() {
        stubPublish(correlation -> Thread.currentThread().interrupt());

        try {
            IllegalStateException exception =
                    assertThrows(IllegalStateException.class, () -> publisher.publish(email));

            assertInstanceOf(InterruptedException.class, exception.getCause());
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    private void stubPublish(Consumer<CorrelationData> action) {
        doAnswer(
                        invocation -> {
                            action.accept(invocation.getArgument(3));
                            return null;
                        })
                .when(rabbitTemplate)
                .send(
                        eq(""),
                        eq("mailrelay.delivery"),
                        any(Message.class),
                        any(CorrelationData.class));
    }
}
