package com.mailrelay.queue;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.mailrelay.SmtpSender;
import jakarta.mail.MessagingException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;

class QueueConsumerTest {

    private final SmtpSender smtpSender = mock(SmtpSender.class);
    private final QueueConsumer consumer = new QueueConsumer(smtpSender);

    private final Message message =
            MessageBuilder.withBody("Subject: Test\r\n\r\nHello!".getBytes(StandardCharsets.UTF_8))
                    .setHeader("sender", "amazon@example.com")
                    .setHeader("destination", "personal@example.com")
                    .build();

    @Test
    void shouldForwardEmail() throws MessagingException {
        consumer.consume(message);

        verify(smtpSender).send("amazon@example.com", "personal@example.com", message.getBody());
    }

    @Test
    void shouldPropagateDeliveryFailure() throws MessagingException {
        MessagingException failure = new MessagingException("Delivery failed");

        doThrow(failure).when(smtpSender).send(anyString(), anyString(), any(byte[].class));

        MessagingException exception =
                assertThrows(MessagingException.class, () -> consumer.consume(message));

        assertSame(failure, exception);
    }
}
