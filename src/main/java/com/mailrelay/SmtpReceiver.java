package com.mailrelay;

import com.mailrelay.alias.AliasService;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.subethamail.smtp.TooMuchDataException;
import org.subethamail.smtp.helper.SimpleMessageListener;
import org.subethamail.smtp.server.SMTPServer;

@Configuration
public class SmtpReceiver {

    @Bean(initMethod = "start", destroyMethod = "stop")
    public SMTPServer smtpServer(AliasService aliasService) throws UnknownHostException {

        SimpleMessageListener listener =
                new SimpleMessageListener() {

                    @Override
                    public boolean accept(String sender, String recipient) {
                        return aliasService.findDestination(recipient).isPresent();
                    }

                    @Override
                    public void deliver(String sender, String recipient, InputStream data)
                            throws TooMuchDataException, IOException {
                        System.out.println("FROM: " + sender);
                        System.out.println("TO: " + recipient);
                        System.out.println(new String(data.readAllBytes(), StandardCharsets.UTF_8));
                    }
                };

        return SMTPServer.port(2525)
                .bindAddress(InetAddress.getByName("127.0.0.1"))
                .simpleMessageListener(listener)
                .build();
    }
}
