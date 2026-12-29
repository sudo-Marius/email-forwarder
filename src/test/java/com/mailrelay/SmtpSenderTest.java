package com.mailrelay;

import static org.junit.jupiter.api.Assertions.*;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.subethamail.smtp.server.SMTPServer;

class SmtpSenderTest {

    @Test
    void shouldSendEmailToDestination() throws Exception {

        AtomicReference<String> receivedFrom = new AtomicReference<>();
        AtomicReference<String> receivedTo = new AtomicReference<>();
        AtomicReference<String> receivedData = new AtomicReference<>();

        SMTPServer server =
                SMTPServer.port(0)
                        .bindAddress(InetAddress.getByName("127.0.0.1"))
                        .messageHandler((ctx, from, to, data) -> {
                            receivedFrom.set(from);
                            receivedTo.set(to);
                            receivedData.set(new String(data, StandardCharsets.UTF_8));
                        })
                        .build();

        server.start();

        try {
            SmtpSender sender = new SmtpSender(server.getPortAllocated());

            byte[] email =
                    """
                    From: amazon@example.com
                    To: amazon@mailrelay.test
                    Subject: Test email

                    Hello from Amazon!
                    """
                            .getBytes(StandardCharsets.UTF_8);

            sender.send("amazon@example.com", "personal@example.com", email);

            assertEquals("amazon@example.com", receivedFrom.get());
            assertEquals("personal@example.com", receivedTo.get());
            assertTrue(receivedData.get().contains("Hello from Amazon!"));
            assertTrue(receivedData.get().contains("To: amazon@mailrelay.test"));

        } finally {
            server.stop();
        }
    }
}
