package com.mailrelay;

import jakarta.mail.Address;
import jakarta.mail.MessagingException;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayInputStream;
import java.util.Properties;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmtpSender {
    private final int port;

    public SmtpSender(@Value("${mailrelay.smtp.sender.port:2526}") int port) {
        this.port = port;
    }

    public void send(String from, String destination, byte[] data) throws MessagingException {

        Properties properties = new Properties();
        properties.setProperty("mail.smtp.host", "127.0.0.1");
        properties.setProperty("mail.smtp.port", String.valueOf(port));
        properties.setProperty("mail.smtp.from", from);
        properties.setProperty("mail.smtp.connectiontimeout", "5000");
        properties.setProperty("mail.smtp.timeout", "5000");
        properties.setProperty("mail.smtp.writetimeout", "5000");

        Session session = Session.getInstance(properties);

        MimeMessage message = new MimeMessage(session, new ByteArrayInputStream(data));

        try (Transport transport = session.getTransport("smtp")) {
            transport.connect();

            transport.sendMessage(message, new Address[] {new InternetAddress(destination)});
        }
    }
}
