package com.festdescans.api.adapter.out.mail;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.festdescans.api.domain.contact.ContactRequest;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

/** Against a minimal SMTP server on a local port: the real JavaMail client and the real wire format. */
class MailContactNotifierTest {

    private static final ContactRequest CONTACT = new ContactRequest("c1", "Maria Puig", "maria@example.com",
            "600 000 000", "Voldria informació sobre matalassos.\nGràcies!", false,
            Instant.parse("2026-11-01T10:00:00Z"));

    private FakeSmtpServer smtp;

    @BeforeEach
    void start() throws IOException {
        smtp = new FakeSmtpServer();
    }

    @AfterEach
    void stop() throws IOException {
        smtp.close();
    }

    private MailContactNotifier notifier(int port) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost("localhost");
        sender.setPort(port);
        Properties props = new Properties();
        props.put("mail.smtp.connectiontimeout", "2000");
        props.put("mail.smtp.timeout", "2000");
        sender.setJavaMailProperties(props);
        // Synchronous executor: the test sees the result of the send.
        return new MailContactNotifier(sender, "web@festdescans.com", "https://admin.festdescans.com", Runnable::run);
    }

    @Test
    void emailsTheMessageToEveryRecipientWithTheVisitorAsReplyTo() throws Exception {
        notifier(smtp.port()).contactReceived(CONTACT, List.of("botiga@festdescans.com", "pere@festdescans.com"));

        assertThat(smtp.recipients()).containsExactlyInAnyOrder(
                "web@festdescans.com", "botiga@festdescans.com", "pere@festdescans.com");
        MimeMessage mail = smtp.lastMessage();
        assertThat(mail.getFrom()[0].toString()).isEqualTo("web@festdescans.com");
        assertThat(mail.getReplyTo()[0].toString()).isEqualTo("maria@example.com");
        // Bcc: recipients don't see each other.
        assertThat(mail.getHeader("Bcc")).isNull();
        assertThat(mail.getSubject()).isEqualTo("Nuevo mensaje de contacto de Maria Puig");
        assertThat(((String) mail.getContent()).replace("\r\n", "\n"))
                .contains("Nombre:   Maria Puig", "Email:    maria@example.com", "Teléfono: 600 000 000",
                        "Fecha:    01/11/2026 11:00", "Voldria informació sobre matalassos.\nGràcies!",
                        "https://admin.festdescans.com/dashboard/contacts");
    }

    @Test
    void keepsLineBreaksInTheNameOutOfTheHeaders() throws Exception {
        ContactRequest sneaky = new ContactRequest("c2", "Maria\r\nBcc: victim@example.com", "maria@example.com",
                null, "Voldria informació.", false, Instant.parse("2026-11-01T10:00:00Z"));

        notifier(smtp.port()).contactReceived(sneaky, List.of("botiga@festdescans.com"));

        assertThat(smtp.recipients()).containsExactlyInAnyOrder("web@festdescans.com", "botiga@festdescans.com");
        assertThat(smtp.lastMessage().getSubject()).isEqualTo("Nuevo mensaje de contacto de Maria Bcc: victim@example.com");
        assertThat(((String) smtp.lastMessage().getContent())).doesNotContain("Teléfono");
    }

    @Test
    void neverThrowsWhenTheSmtpServerIsDown() throws IOException {
        int closedPort = smtp.port();
        smtp.close();

        assertThatCode(() -> notifier(closedPort).contactReceived(CONTACT, List.of("botiga@festdescans.com")))
                .doesNotThrowAnyException();
    }

    /** Just enough SMTP for JavaMail: no TLS, no auth. One connection at a time. */
    private static final class FakeSmtpServer implements AutoCloseable {

        private final ServerSocket server = new ServerSocket(0);
        private final List<String> recipients = new CopyOnWriteArrayList<>();
        private final List<byte[]> messages = new CopyOnWriteArrayList<>();
        private final Thread thread;

        FakeSmtpServer() throws IOException {
            thread = Thread.ofVirtual().start(this::serve);
        }

        int port() {
            return server.getLocalPort();
        }

        List<String> recipients() {
            return List.copyOf(recipients);
        }

        MimeMessage lastMessage() throws Exception {
            assertThat(messages).isNotEmpty();
            return new MimeMessage(Session.getInstance(new Properties()),
                    new ByteArrayInputStream(messages.getLast()));
        }

        private void serve() {
            while (!server.isClosed()) {
                try (Socket socket = server.accept()) {
                    session(socket);
                } catch (IOException e) {
                    if (!server.isClosed()) {
                        throw new UncheckedIOException(e);
                    }
                }
            }
        }

        private void session(Socket socket) throws IOException {
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            OutputStream out = socket.getOutputStream();
            reply(out, "220 localhost ESMTP fake");
            String line;
            while ((line = in.readLine()) != null) {
                String command = line.toUpperCase(java.util.Locale.ROOT);
                if (command.startsWith("EHLO") || command.startsWith("HELO")) {
                    reply(out, "250-localhost\r\n250 8BITMIME");
                } else if (command.startsWith("RCPT TO:")) {
                    recipients.add(line.substring(line.indexOf('<') + 1, line.indexOf('>')));
                    reply(out, "250 OK");
                } else if (command.equals("DATA")) {
                    reply(out, "354 End data with <CR><LF>.<CR><LF>");
                    StringBuilder data = new StringBuilder();
                    String dataLine;
                    while ((dataLine = in.readLine()) != null && !dataLine.equals(".")) {
                        data.append(dataLine.startsWith("..") ? dataLine.substring(1) : dataLine).append("\r\n");
                    }
                    messages.add(data.toString().getBytes(StandardCharsets.UTF_8));
                    reply(out, "250 OK queued");
                } else if (command.equals("QUIT")) {
                    reply(out, "221 Bye");
                    return;
                } else {
                    reply(out, "250 OK"); // MAIL FROM, RSET, NOOP
                }
            }
        }

        private static void reply(OutputStream out, String text) throws IOException {
            out.write((text + "\r\n").getBytes(StandardCharsets.UTF_8));
            out.flush();
        }

        @Override
        public void close() throws IOException {
            server.close();
            thread.interrupt();
        }
    }
}
