package com.mailrelay.queue;

import com.mailrelay.SmtpSender;
import com.rabbitmq.client.Channel;
import jakarta.mail.MessagingException;
import java.io.IOException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class QueueConsumer {

    private final SmtpSender smtpSender;

    public QueueConsumer(SmtpSender smtpSender) {
        this.smtpSender = smtpSender;
    }

    @RabbitListener(queues = QueueConfiguration.DELIVERY_QUEUE, ackMode = "MANUAL")
    public void consume(Message message, Channel channel) throws IOException {
        String sender = message.getMessageProperties().getHeader("sender");
        String destination = message.getMessageProperties().getHeader("destination");
        long deliveryTag = message.getMessageProperties().getDeliveryTag();

        try {
            smtpSender.send(sender, destination, message.getBody());
        } catch (MessagingException e) {
            channel.basicReject(deliveryTag, true);
            return;
        }

        channel.basicAck(deliveryTag, false);
    }
}
