package com.festdescans.api.adapter.out.mailworker;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.festdescans.api.domain.contact.ContactRequest;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Against a local HTTP server standing in for the mail Worker (apps/mail-worker). */
class MailWorkerContactNotifierTest {

    private static final String TOKEN = "worker-token-0123456789abcdef0123456789";
    private static final ContactRequest CONTACT = new ContactRequest("c1", "Maria Puig", "maria@example.com",
            "600 000 000", "Voldria informació sobre matalassos.\nGràcies!", false,
            Instant.parse("2026-11-01T10:00:00Z"));

    private record Received(String path, String authorization, JsonNode body) {
    }

    private final JsonMapper json = JsonMapper.builder().build();
    private final List<Received> received = new CopyOnWriteArrayList<>();
    private volatile int status = 200;
    private volatile String answer = "{\"sent\":[],\"failed\":[]}";
    private HttpServer server;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            received.add(new Received(exchange.getRequestURI().getPath(),
                    exchange.getRequestHeaders().getFirst("Authorization"), json.readTree(body)));
            byte[] out = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, out.length);
            exchange.getResponseBody().write(out);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private MailWorkerContactNotifier notifier(URI url) {
        // Synchronous executor: the test sees the result of the call.
        return new MailWorkerContactNotifier(url, TOKEN, "https://admin.festdescans.com", Duration.ofSeconds(2),
                Runnable::run);
    }

    private URI url() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @Test
    void postsTheMessageToTheWorkerWithTheToken() {
        notifier(url()).contactReceived(CONTACT, List.of("botiga@festdescans.com", "pere@festdescans.com"));

        assertThat(received).singleElement().satisfies(r -> {
            assertThat(r.path()).isEqualTo("/send");
            assertThat(r.authorization()).isEqualTo("Bearer " + TOKEN);
            List<String> to = new java.util.ArrayList<>();
            r.body().path("to").forEach(t -> to.add(t.asString()));
            assertThat(to).containsExactly("botiga@festdescans.com", "pere@festdescans.com");
            assertThat(r.body().path("replyTo").asString()).isEqualTo("maria@example.com");
            assertThat(r.body().path("subject").asString()).isEqualTo("Nuevo mensaje de contacto de Maria Puig");
            assertThat(r.body().path("text").asString()).contains("Nombre:   Maria Puig", "Email:    maria@example.com",
                    "Teléfono: 600 000 000", "Fecha:    01/11/2026 11:00",
                    "Voldria informació sobre matalassos.\nGràcies!",
                    "https://admin.festdescans.com/dashboard/contacts");
        });
    }

    @Test
    void keepsLineBreaksInTheNameOutOfTheSubject() {
        ContactRequest sneaky = new ContactRequest("c2", "Maria\r\nBcc: victim@example.com", "maria@example.com",
                null, "Voldria informació.", false, Instant.parse("2026-11-01T10:00:00Z"));

        notifier(url()).contactReceived(sneaky, List.of("botiga@festdescans.com"));

        assertThat(received.getFirst().body().path("subject").asString())
                .isEqualTo("Nuevo mensaje de contacto de Maria Bcc: victim@example.com");
        assertThat(received.getFirst().body().path("text").asString()).doesNotContain("Teléfono");
    }

    @Test
    void neverThrowsWhenTheWorkerRejectsSomeRecipients() {
        status = 502;
        answer = "{\"sent\":[],\"failed\":[{\"to\":\"botiga@festdescans.com\",\"code\":\"E_RECIPIENT_NOT_ALLOWED\"}]}";

        assertThatCode(() -> notifier(url()).contactReceived(CONTACT, List.of("botiga@festdescans.com")))
                .doesNotThrowAnyException();
        assertThat(received).hasSize(1);
    }

    @Test
    void neverThrowsWhenTheWorkerIsUnreachable() {
        URI closed = url();
        server.stop(0);

        assertThatCode(() -> notifier(closed).contactReceived(CONTACT, List.of("botiga@festdescans.com")))
                .doesNotThrowAnyException();
    }
}
