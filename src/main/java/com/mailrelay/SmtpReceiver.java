package com.mailrelay;

import com.mailrelay.alias.AliasService;
import jakarta.mail.MessagingException;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.UnknownHostException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.subethamail.smtp.TooMuchDataException;
import org.subethamail.smtp.helper.SimpleMessageListener;
import org.subethamail.smtp.server.SMTPServer;

@Configuration
public class SmtpReceiver {

    @Bean(initMethod = "start", destroyMethod = "stop")
    public SMTPServer smtpServer(AliasService aliasService, SmtpSender smtpSender)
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
                            smtpSender.send(sender, destination, email);
                        } catch (MessagingException e) {
                            throw new IOException("Email forwarding failed", e);
                        }
                    }
                };

        return SMTPServer.port(2525)
                .bindAddress(InetAddress.getByName("127.0.0.1"))
                .simpleMessageListener(listener)
                .build();
    }
}
