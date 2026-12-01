package com.festdescans.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.festdescans.api.adapter.out.password.Argon2PasswordHasher;
import com.festdescans.api.adapter.out.persistence.EmbeddedPostgresDatabase;
import com.jayway.jsonpath.JsonPath;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

/**
 * The whole application (all adapters, real wiring, Flyway) against a real PostgreSQL. One test walks the
 * main flows of the public site and the back office.
 */
@SpringBootTest(classes = FestPageApplication.class, properties = "festpage.web.jwt-secret=end-to-end-test-secret-0123456789abcdef")
@AutoConfigureMockMvc
class FestPageApplicationTest {

    private static final EmbeddedPostgresDatabase DB = EmbeddedPostgresDatabase.create();
    private static final Path MEDIA_DIR = createMediaDir();

    private static Path createMediaDir() {
        try {
            Path dir = Files.createTempDirectory("festpage-media-");
            dir.toFile().deleteOnExit();
            return dir;
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", DB::jdbcUrl);
        registry.add("spring.datasource.username", DB::username);
        registry.add("spring.datasource.password", DB::password);
        registry.add("festpage.media.dir", MEDIA_DIR::toString);
        registry.add("festpage.media.public-url", () -> "https://api.test/media");
    }

    @Autowired
    MockMvcTester mvc;
    @Autowired
    JdbcClient jdbc;

    @Test
    void publicSiteAndBackOfficeWorkEndToEnd() throws Exception {
        assertThat(mvc.get().uri("/api/products")).hasStatusOk().bodyJson().extractingPath("$.total").isEqualTo(0);

        // Back-office login (admin users are created with SQL, as in production).
        jdbc.sql("""
                insert into "AdminUser" (id, email, "passwordHash", name, "updatedAt")
                values ('cadmin1', 'admin@festdescans.com', ?, 'Admin', now())""")
                .param(new Argon2PasswordHasher().hash("s3cret-password")).update();
        MvcTestResult login = mvc.post().uri("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@festdescans.com\",\"password\":\"s3cret-password\"}").exchange();
        assertThat(login).hasStatusOk();
        String bearer = "Bearer " + JsonPath.read(login.getResponse().getContentAsString(), "$.token");
        assertThat(mvc.get().uri("/api/admin/auth/me").header("Authorization", bearer)).hasStatusOk().bodyJson()
                .extractingPath("$.email").isEqualTo("admin@festdescans.com");

        // Create a product with sizes.
        MvcTestResult created = mvc.post().uri("/api/admin/products").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"name":"Matalàs Test","slug":"matalas-test","price":300,"category":"MATTRESS","featured":true,
                         "translations":{"ca":{"name":"Matalàs de prova","description":"Descripció"}},
                         "sizes":[{"width":150,"length":190,"price":350},{"width":90,"length":190,"price":300}]}""")
                .exchange();
        assertThat(created).hasStatus(201).bodyJson().extractingPath("$.id").asString().matches("^c[0-9a-z]{24}$");
        String productId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");
        assertThat(mvc.get().uri("/api/products/matalas-test")).bodyJson().extractingPath("$.sizes[*].width")
                .asArray().containsExactly(90, 150);
        assertThat(mvc.get().uri("/api/products/matalas-test")).bodyJson().extractingPath("$.translations.ca.name")
                .isEqualTo("Matalàs de prova");

        // Upload a picture: written under MEDIA_DIR, stored as a URL, served back at /media with a long cache.
        byte[] jpeg = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 1, 2, 3};
        MvcTestResult uploaded = mvc.post().uri("/api/admin/products/" + productId + "/images")
                .header("Authorization", bearer).multipart()
                .file(new MockMultipartFile("file", "foto.jpg", "image/jpeg", jpeg)).exchange();
        assertThat(uploaded).hasStatus(201);
        String url = JsonPath.read(uploaded.getResponse().getContentAsString(), "$.images[0].url");
        assertThat(url).startsWith("https://api.test/media/products/" + productId + "/").endsWith(".jpg");
        String path = url.substring("https://api.test".length());
        MvcTestResult served = mvc.get().uri(path).exchange();
        assertThat(served).hasStatusOk().hasContentType("image/jpeg");
        assertThat(served.getResponse().getContentAsByteArray()).isEqualTo(jpeg);
        assertThat(served.getResponse().getHeader("Cache-Control")).isEqualTo("max-age=31536000, public, immutable");
        assertThat(mvc.get().uri("/api/products/matalas-test")).bodyJson().extractingPath("$.images[0].url")
                .isEqualTo(url);
        assertThat(mvc.get().uri("/media/products/nope.jpg")).hasStatus(404);
        // Rejected by Spring Security's firewall before it reaches the file handler.
        assertThat(mvc.get().uri("/media/../application.yml")).hasStatus4xxClientError();

        // Place an order: price frozen at order time.
        MvcTestResult order = mvc.post().uri("/api/orders").contentType(MediaType.APPLICATION_JSON).content("""
                {"customerName":"Joan","customerEmail":"joan@example.com",
                 "items":[{"productId":"%s","quantity":2}]}""".formatted(productId)).exchange();
        assertThat(order).hasStatus(201).bodyJson().extractingPath("$.items[0].unitPrice").isEqualTo(300.0);
        String orderId = JsonPath.read(order.getResponse().getContentAsString(), "$.id");

        mvc.put().uri("/api/admin/products/" + productId).header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"price\":999}").exchange();
        assertThat(mvc.get().uri("/api/admin/orders").header("Authorization", bearer)).hasStatusOk().bodyJson()
                .isLenientlyEqualTo("""
                        {"total":1,"data":[{"status":"PENDING","customer":{"email":"joan@example.com"},
                         "items":[{"unitPrice":300.00,"product":{"name":"Matalàs Test","price":999.00}}]}]}""");
        assertThat(mvc.patch().uri("/api/admin/orders/" + orderId + "/status").header("Authorization", bearer)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELIVERED\"}")).hasStatusOk();

        // A product with orders cannot be deleted.
        assertThat(mvc.delete().uri("/api/admin/products/" + productId).header("Authorization", bearer))
                .hasStatus(409);

        // Contact form (Turnstile not configured here) and the back-office inbox.
        assertThat(mvc.post().uri("/api/contacts").contentType(MediaType.APPLICATION_JSON).content("""
                {"name":"Maria","email":"maria@example.com","message":"Voldria informació sobre matalassos."}"""))
                .hasStatus(201);
        MvcTestResult inbox = mvc.get().uri("/api/admin/contacts?read=false").header("Authorization", bearer).exchange();
        assertThat(inbox).bodyJson().extractingPath("$.total").isEqualTo(1);
        String contactId = JsonPath.read(inbox.getResponse().getContentAsString(), "$.data[0].id");
        assertThat(mvc.patch().uri("/api/admin/contacts/" + contactId + "/read").header("Authorization", bearer))
                .hasStatusOk();
        assertThat(mvc.delete().uri("/api/admin/contacts/" + contactId).header("Authorization", bearer))
                .hasStatus(204);

        assertThat(mvc.get().uri("/health")).hasStatusOk();
        assertThat(mvc.get().uri("/docs/json")).hasStatusOk();
    }

    @Test
    void healthGroupsForTheKubernetesProbes() {
        assertThat(mvc.get().uri("/health/liveness")).hasStatusOk().bodyJson().isStrictlyEqualTo("{\"status\":\"UP\"}");
        assertThat(mvc.get().uri("/health/readiness")).hasStatusOk().bodyJson().isStrictlyEqualTo("{\"status\":\"UP\"}");
        // Overall health includes the database, without exposing details.
        assertThat(mvc.get().uri("/health")).hasStatusOk().bodyJson().isLenientlyEqualTo("{\"status\":\"UP\"}");
        assertThat(mvc.get().uri("/health")).bodyJson().doesNotHavePath("$.components");
    }

    @Test
    void onlyTheHealthEndpointIsExposed() {
        for (String path : new String[] {"/env", "/beans", "/configprops", "/info", "/actuator/health", "/actuator"}) {
            assertThat(mvc.get().uri(path)).as(path).hasStatus(404);
        }
    }
}
