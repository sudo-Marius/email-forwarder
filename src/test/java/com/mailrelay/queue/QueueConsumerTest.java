package com.mailrelay.queue;

import static org.mockito.Mockito.*;

import com.mailrelay.SmtpSender;
import com.rabbitmq.client.Channel;
import jakarta.mail.MessagingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

class QueueConsumerTest {

    private SmtpSender smtpSender;
    private Channel channel;
    private QueueConsumer queueConsumer;
    private Message message;

    @BeforeEach
    void setUp() {
        smtpSender = mock(SmtpSender.class);
        channel = mock(Channel.class);
        queueConsumer = new QueueConsumer(smtpSender);

        MessageProperties properties = new MessageProperties();
        properties.setHeader("sender", "amazon@example.com");
        properties.setHeader("destination", "personal@example.com");
        properties.setDeliveryTag(1L);

        message = new Message(new byte[] {1, 2, 3}, properties);
    }

    @Test
    void shouldAcknowledgeSuccessfulDelivery() throws Exception {
        queueConsumer.consume(message, channel);

        verify(smtpSender).send("amazon@example.com", "personal@example.com", message.getBody());

        verify(channel).basicAck(1L, false);
        verify(channel, never()).basicReject(1L, true);
    }

    @Test
    void shouldRequeueFailedDelivery() throws Exception {
        doThrow(new MessagingException("Delivery failed"))
                .when(smtpSender)
                .send("amazon@example.com", "personal@example.com", message.getBody());

        queueConsumer.consume(message, channel);

        verify(channel).basicReject(1L, true);
        verify(channel, never()).basicAck(1L, false);
    }
}
