package com.festdescans.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.festdescans.api.adapter.out.persistence.EmbeddedPostgresDatabase;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

/**
 * The first start on production: a database created by Prisma (schema + data, no Flyway history).
 * The app must record a baseline at V1 (never run V1 over it), apply only the later migrations, and serve the
 * existing data.
 */
@SpringBootTest(classes = FestPageApplication.class, properties = "festpage.web.jwt-secret=end-to-end-test-secret-0123456789abcdef")
@AutoConfigureMockMvc
class PrismaBaselineTest {

    private static final EmbeddedPostgresDatabase DB = prismaDatabase();

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", DB::jdbcUrl);
        registry.add("spring.datasource.username", DB::username);
        registry.add("spring.datasource.password", DB::password);
    }

    @Autowired
    JdbcClient jdbc;
    @Autowired
    MockMvcTester mvc;

    @Test
    void baselinesTheSchemaAndServesTheExistingData() {
        assertThat(jdbc.sql("select version || ' ' || type from flyway_schema_history").query(String.class).list())
                .containsExactly("1 BASELINE", "2 SQL", "3 SQL", "4 SQL", "5 SQL", "6 SQL", "7 SQL", "8 SQL"); // add each new V<n> migration here
        assertThat(mvc.get().uri("/api/products/matalas")).hasStatusOk().bodyJson()
                .isLenientlyEqualTo("{\"id\":\"cprod1\",\"name\":\"Matalàs\",\"price\":499.90}");
        // V6 seeds the FAQ the site showed until then, in both languages and in order.
        assertThat(mvc.get().uri("/api/faqs")).hasStatusOk().bodyJson().extractingPath("$[*].es.question").asArray()
                .hasSize(7).startsWith("¿Dónde está la tienda Fest Descans?");
        // V7 replaces the old contact email and the Saturday hours in the seeded answers.
        assertThat(mvc.get().uri("/api/faqs")).hasStatusOk().bodyJson().extractingPath("$[0].ca.answer").asString()
                .contains("contact@fest.cat").doesNotContain("info@fest.cat");
        assertThat(mvc.get().uri("/api/faqs")).hasStatusOk().bodyJson().extractingPath("$[1].es.answer").asString()
                .endsWith("Sábado y domingo, cerrado.").doesNotContain("Sábado, de");
        // V8 sets the new weekday hours and adds the unit number to the address.
        assertThat(mvc.get().uri("/api/faqs")).hasStatusOk().bodyJson().extractingPath("$[1].ca.answer").asString()
                .startsWith("De dilluns a divendres, de 9:00 a 13:00 i de 17:00 a 19:00.");
        assertThat(mvc.get().uri("/api/faqs")).hasStatusOk().bodyJson().extractingPath("$[1].es.answer").asString()
                .startsWith("De lunes a viernes, de 9:00 a 13:00 y de 17:00 a 19:00.");
        assertThat(mvc.get().uri("/api/faqs")).hasStatusOk().bodyJson().extractingPath("$[0].es.answer").asString()
                .contains("Carrer Lluís Homs, 3 (Local 1G1), 43800 Valls");
    }

    /** What production looks like before the first Java deploy: the V1 schema, created by Prisma. */
    private static EmbeddedPostgresDatabase prismaDatabase() {
        EmbeddedPostgresDatabase db = EmbeddedPostgresDatabase.create();
        DataSource ds = db.dataSource();
        execute(ds, resource("db/migration/V1__init.sql"));
        execute(ds, """
                CREATE TABLE "_prisma_migrations" ("id" VARCHAR(36) PRIMARY KEY, "migration_name" VARCHAR(255) NOT NULL);
                INSERT INTO "_prisma_migrations" VALUES ('1', '20260524132142_test_1'), ('2', '20260524133555_v2'),
                                                        ('3', '20260525081137_v3');
                INSERT INTO "Product" (id, name, slug, price, category, "updatedAt")
                VALUES ('cprod1', 'Matalàs', 'matalas', 499.90, 'MATTRESS', now());""");
        return db;
    }

    private static void execute(DataSource ds, String sql) {
        try (Connection c = ds.getConnection()) {
            c.createStatement().execute(sql);
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String resource(String path) {
        try (InputStream in = PrismaBaselineTest.class.getClassLoader().getResourceAsStream(path)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
