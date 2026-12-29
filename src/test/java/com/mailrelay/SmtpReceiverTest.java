package com.mailrelay;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.mailrelay.alias.AliasService;
import com.mailrelay.queue.QueuePublisher;
import com.mailrelay.queue.QueuedEmail;
import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.subethamail.smtp.server.SMTPServer;

class SmtpReceiverTest {

    private SMTPServer server;
    private Socket socket;
    private BufferedReader reader;
    private BufferedWriter writer;
    private QueuePublisher publisher;

    @BeforeEach
    void setUp() throws Exception {
        publisher = mock(QueuePublisher.class);

        server = new SmtpReceiver().smtpServer(new AliasService(), publisher, 0);

        server.start();

        socket = new Socket("127.0.0.1", server.getPortAllocated());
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
        verifyNoInteractions(publisher);
    }

    @Test
    void shouldPublishEmailToQueue() throws Exception {
        command("RCPT TO:<amazon@mailrelay.test>");
        command("DATA");

        String response = command("Subject: Test\r\n\r\nHello from Amazon!\r\n.");

        assertTrue(response.startsWith("250"));

        ArgumentCaptor<QueuedEmail> captor = ArgumentCaptor.forClass(QueuedEmail.class);

        verify(publisher).publish(captor.capture());

        QueuedEmail email = captor.getValue();

        assertEquals("amazon@example.com", email.sender());
        assertEquals("personal@example.com", email.destination());

        assertTrue(new String(email.data(), StandardCharsets.UTF_8).contains("Hello from Amazon!"));
    }

    @Test
    void shouldNotAcceptEmailWhenPublishingFails() throws Exception {
        doThrow(new IllegalStateException("Publishing failed"))
                .when(publisher)
                .publish(any(QueuedEmail.class));

        command("RCPT TO:<amazon@mailrelay.test>");
        command("DATA");

        String response = command("Subject: Test\r\n\r\nHello from Amazon!\r\n.");

        assertTrue(response == null || response.startsWith("4"));

        verify(publisher).publish(any(QueuedEmail.class));
    }

    private String command(String command) throws IOException {
        writer.write(command + "\r\n");
        writer.flush();
        return reader.readLine();
    }
}
