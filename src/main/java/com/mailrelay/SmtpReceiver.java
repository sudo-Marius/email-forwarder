package com.mailrelay;

import com.mailrelay.alias.AliasService;
import com.mailrelay.queue.QueuePublisher;
import com.mailrelay.queue.QueuedEmail;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.UnknownHostException;
import org.springframework.amqp.AmqpException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.subethamail.smtp.TooMuchDataException;
import org.subethamail.smtp.helper.SimpleMessageListener;
import org.subethamail.smtp.server.SMTPServer;

@Configuration
public class SmtpReceiver {

    @Bean(initMethod = "start", destroyMethod = "stop")
    public SMTPServer smtpServer(
            AliasService aliasService,
            QueuePublisher publisher,
            @Value("${mailrelay.smtp.receiver.port:2525}") int port)
            throws UnknownHostException {

        SimpleMessageListener listener =
                new SimpleMessageListener() {

                    @Override
                    public boolean accept(String sender, String recipient) {
                        return aliasService.findDestination(recipient).isPresent();
                    }

                    @Override
                    public void deliver(String sender, String recipient, InputStream data)
                            throws TooMuchDataException, IOException {
                        String destination = aliasService.findDestination(recipient).orElseThrow();

                        byte[] email = data.readAllBytes();

                        try {
                            publisher.publish(new QueuedEmail(sender, destination, email));
                        } catch (AmqpException | IllegalStateException e) {
                            throw new IOException("Email queueing failed", e);
                        }
                    }
                };

        return SMTPServer.port(port)
                .bindAddress(InetAddress.getByName("127.0.0.1"))
                .simpleMessageListener(listener)
                .build();
    }
}
