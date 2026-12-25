package com.mailrelay;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.subethamail.smtp.server.SMTPServer;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

@Configuration
public class SmtpReceiver {

    @Bean(initMethod = "start", destroyMethod = "stop")
    public SMTPServer smtpServer() throws UnknownHostException {
        return SMTPServer
                .port(2525)
                .bindAddress(InetAddress.getByName("127.0.0.1"))
                .messageHandler((ctx, from, to, data) -> {
                    System.out.println("FROM: " + from);
                    System.out.println("TO: " + to);
                    System.out.println(new String(data, StandardCharsets.UTF_8));
                }).build();
    }
}
