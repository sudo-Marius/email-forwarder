package com.mailrelay;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.mailrelay.alias.AliasService;
import jakarta.mail.MessagingException;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.subethamail.smtp.server.SMTPServer;

class SmtpReceiverTest {

    private SMTPServer server;
    private SmtpSender smtpSender;
    private Socket socket;
    private BufferedReader reader;
    private BufferedWriter writer;

    @BeforeEach
    void setUp() throws Exception {
        smtpSender = mock(SmtpSender.class);

        server = new SmtpReceiver().smtpServer(new AliasService(), smtpSender);

        server.start();

        socket = new Socket("127.0.0.1", 2525);
        socket.setSoTimeout(5000);

        reader =
                new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));

        writer =
                new BufferedWriter(
                        new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));

        assertTrue(reader.readLine().startsWith("220"));
        command("HELO localhost");
        command("MAIL FROM:<amazon@example.com>");
    }

    @AfterEach
    void tearDown() throws Exception {
        try {
            if (socket != null) {
                socket.close();
            }
        } finally {
            if (server != null) {
                server.stop();
            }
        }
    }

    @Test
    void shouldRejectUnknownAlias() throws Exception {
        String response = command("RCPT TO:<unknown@mailrelay.test>");

        assertTrue(response.startsWith("553"));
        verifyNoInteractions(smtpSender);
    }

    @Test
    void shouldForwardEmailToDestination() throws Exception {
        command("RCPT TO:<amazon@mailrelay.test>");
        command("DATA");

        String response = command("Subject: Test\r\n\r\nHello from Amazon!\r\n.");

        assertTrue(response.startsWith("250"));

        verify(smtpSender)
                .send(eq("amazon@example.com"), eq("personal@example.com"), any(byte[].class));
    }

    @Test
    void shouldHandleForwardingFailure() throws Exception {
        doThrow(new MessagingException("Delivery failed"))
                .when(smtpSender)
                .send(anyString(), anyString(), any(byte[].class));

        command("RCPT TO:<amazon@mailrelay.test>");
        command("DATA");

        String response = command("Subject: Test\r\n\r\nHello from Amazon!\r\n.");

        assertTrue(response == null || response.startsWith("4") || response.startsWith("5"));

        verify(smtpSender)
                .send(eq("amazon@example.com"), eq("personal@example.com"), any(byte[].class));
    }

    private String command(String command) throws IOException {
        writer.write(command + "\r\n");
        writer.flush();
        return reader.readLine();
    }
}
