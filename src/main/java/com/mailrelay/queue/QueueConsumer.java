package com.mailrelay.queue;

import com.mailrelay.SmtpSender;
import jakarta.mail.MessagingException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

@Service
public class QueueConsumer {

    private final SmtpSender smtpSender;

    public QueueConsumer(SmtpSender smtpSender) {
        this.smtpSender = smtpSender;
    }

    @RabbitListener(queues = QueueConfiguration.DELIVERY_QUEUE)
    public void consume(Message message) throws MessagingException {
        String sender = message.getMessageProperties().getHeader("sender");
        String destination = message.getMessageProperties().getHeader("destination");

        smtpSender.send(sender, destination, message.getBody());
    }
}
