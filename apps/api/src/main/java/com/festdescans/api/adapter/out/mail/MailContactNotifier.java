package com.festdescans.api.adapter.out.mail;

import com.festdescans.api.application.port.out.ContactNotifier;
import com.festdescans.api.domain.contact.ContactRequest;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;

/**
 * Emails every contact form message to the configured recipients over SMTP (Spring's {@link JavaMailSender},
 * configured by {@code spring.mail.*}).
 *
 * <p>Sending runs on the given executor, so the visitor's request never waits for the SMTP server. Failures are
 * logged (message id only, no personal data) and never reach the caller: the message is already stored and
 * visible in the back office. Reply-To is the visitor, so "Reply" in the mail client answers them directly.
 */
public final class MailContactNotifier implements ContactNotifier, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(MailContactNotifier.class);
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ROOT).withZone(ZoneId.of("Europe/Madrid"));

    private final JavaMailSender sender;
    private final String from;
    private final String adminUrl;
    private final Executor executor;

    public MailContactNotifier(JavaMailSender sender, String from, String adminUrl, Executor executor) {
        this.sender = sender;
        this.from = from;
        this.adminUrl = adminUrl;
        this.executor = executor;
    }

    @Override
    public void contactReceived(ContactRequest contact, List<String> recipients) {
        executor.execute(() -> send(contact, recipients));
    }

    /** On shutdown, waits for the emails being sent (bounded by the SMTP timeouts). */
    @Override
    public void close() {
        if (executor instanceof ExecutorService service) {
            service.close();
        }
    }

    private void send(ContactRequest contact, List<String> recipients) {
        try {
            sender.send(message(contact, recipients));
            log.info("Contact message {} forwarded to {} recipient(s)", contact.id(), recipients.size());
        } catch (MessagingException | RuntimeException e) {
            log.warn("Could not forward contact message {} by email: {}", contact.id(), e.toString());
        }
    }

    MimeMessage message(ContactRequest contact, List<String> recipients) throws MessagingException {
        MimeMessage mime = sender.createMimeMessage();
        MimeMessageHelper mail = new MimeMessageHelper(mime, StandardCharsets.UTF_8.name());
        mail.setFrom(from);
        // Bcc: each recipient sees only their own address, and an empty "To" is accepted by every SMTP server.
        mail.setTo(from);
        mail.setBcc(recipients.toArray(String[]::new));
        try {
            mail.setReplyTo(contact.email());
        } catch (MessagingException e) {
            // Validated by the web adapter; if it still is not a valid address, send without Reply-To.
            log.debug("Contact message {} has no usable reply address", contact.id());
        }
        mail.setSubject("Nuevo mensaje de contacto de " + singleLine(contact.name()));
        mail.setText(body(contact));
        return mime;
    }

    private String body(ContactRequest contact) {
        StringBuilder text = new StringBuilder()
                .append("Nuevo mensaje desde el formulario de contacto de festdescans.com\n\n")
                .append("Nombre:   ").append(contact.name()).append('\n')
                .append("Email:    ").append(contact.email()).append('\n');
        if (contact.phone() != null && !contact.phone().isBlank()) {
            text.append("Teléfono: ").append(contact.phone()).append('\n');
        }
        text.append("Fecha:    ").append(DATE.format(contact.createdAt())).append("\n\n")
                .append(contact.message()).append("\n\n")
                .append("-- \n")
                .append("Responde a este correo para contestar directamente al cliente.\n")
                .append("Todos los mensajes: ").append(adminUrl).append("/dashboard/contacts\n");
        return text.toString();
    }

    /** Header values must not contain line breaks. */
    private static String singleLine(String value) {
        return value.replaceAll("[\\r\\n\\t]+", " ").strip();
    }
}
