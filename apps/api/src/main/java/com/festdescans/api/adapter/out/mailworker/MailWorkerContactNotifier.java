package com.festdescans.api.adapter.out.mailworker;

import com.festdescans.api.application.port.out.ContactNotifier;
import com.festdescans.api.domain.contact.ContactRequest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Emails contact form messages through the FestPage mail Worker (apps/mail-worker, Cloudflare Email Service):
 * {@code POST <url>/send} with a Bearer token. The cluster has no SMTP: the Worker does the sending.
 *
 * <p>Runs on the given executor, so the visitor's request never waits for it. Failures (Worker down, a recipient
 * not verified in Cloudflare) are logged with the message id and the Worker's error codes only, never personal
 * data, and never reach the caller: the message is already stored and visible in the back office.
 */
public final class MailWorkerContactNotifier implements ContactNotifier, AutoCloseable {

    private static final Logger log = LoggerFactory.getLogger(MailWorkerContactNotifier.class);
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm", Locale.ROOT).withZone(ZoneId.of("Europe/Madrid"));

    private final URI sendUrl;
    private final String token;
    private final String adminUrl;
    private final Duration timeout;
    private final Executor executor;
    private final HttpClient http;
    private final JsonMapper json = JsonMapper.builder().build();

    public MailWorkerContactNotifier(URI workerUrl, String token, String adminUrl, Duration timeout,
            Executor executor) {
        this.sendUrl = workerUrl.resolve("/send");
        this.token = token;
        this.adminUrl = adminUrl;
        this.timeout = timeout;
        this.executor = executor;
        this.http = HttpClient.newBuilder().connectTimeout(timeout).build();
    }

    @Override
    public void contactReceived(ContactRequest contact, List<String> recipients) {
        executor.execute(() -> send(contact, recipients));
    }

    /** On shutdown, waits for the requests in flight (bounded by the timeout). */
    @Override
    public void close() {
        if (executor instanceof ExecutorService service) {
            service.close();
        }
    }

    private void send(ContactRequest contact, List<String> recipients) {
        try {
            HttpRequest request = HttpRequest.newBuilder(sendUrl)
                    .timeout(timeout)
                    .header("Authorization", "Bearer " + token)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body(contact, recipients))))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) {
                log.info("Contact message {} emailed to {} recipient(s)", contact.id(), recipients.size());
            } else {
                log.warn("Contact message {} not emailed to every recipient: mail Worker answered {} {}", contact.id(),
                        response.statusCode(), errorCodes(response.body()));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Contact message {} not emailed: interrupted", contact.id());
        } catch (Exception e) {
            log.warn("Contact message {} not emailed: {}", contact.id(), e.toString());
        }
    }

    Map<String, Object> body(ContactRequest contact, List<String> recipients) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("to", recipients);
        body.put("replyTo", contact.email());
        body.put("subject", "Nuevo mensaje de contacto de " + singleLine(contact.name()));
        body.put("text", text(contact));
        return body;
    }

    private String text(ContactRequest contact) {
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

    /** Only the Worker's error codes (e.g. E_RECIPIENT_NOT_ALLOWED), not the addresses: no personal data in logs. */
    private String errorCodes(String responseBody) {
        try {
            List<String> codes = new java.util.ArrayList<>();
            for (JsonNode failure : json.readTree(responseBody).path("failed")) {
                codes.add(failure.path("code").asString("?"));
            }
            return codes.toString();
        } catch (Exception e) {
            return "";
        }
    }

    /** Header values must not contain line breaks (the Worker rejects them). */
    private static String singleLine(String value) {
        return value.replaceAll("[\\r\\n\\t]+", " ").strip();
    }
}
