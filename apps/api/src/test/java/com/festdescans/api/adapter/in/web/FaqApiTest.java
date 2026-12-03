package com.festdescans.api.adapter.in.web;

import static com.festdescans.api.application.fakes.Fixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;

import com.festdescans.api.domain.faq.Faq;
import com.festdescans.api.domain.faq.FaqText;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester.MockMvcRequestBuilder;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

class FaqApiTest extends WebTestBase {

    private static final String ADMIN = "/api/admin/faqs";
    private static final String BODY = """
            {"ca":{"question":"Porteu a domicili?","answer":"Sí."},
             "es":{"question":"¿Lleváis a domicilio?","answer":"Sí."}}""";

    @BeforeEach
    void seed() {
        db.faqs.put("f2", new Faq("f2", 1, new FaqText("Q2", "A2"), new FaqText("P2", "R2"), T0, T0));
        db.faqs.put("f1", new Faq("f1", 0, new FaqText("Q1", "A1"), new FaqText("P1", "R1"), T0, T0));
    }

    private MvcTestResult send(MockMvcRequestBuilder request, String json) {
        return request.header("Authorization", bearer()).contentType(MediaType.APPLICATION_JSON).content(json)
                .exchange();
    }

    @Test
    void listsTheFaqPubliclyByPosition() {
        assertThat(mvc.get().uri("/api/faqs")).hasStatusOk().bodyJson().isStrictlyEqualTo("""
                [{"id":"f1","position":0,"ca":{"question":"Q1","answer":"A1"},"es":{"question":"P1","answer":"R1"},
                  "createdAt":"2026-11-01T10:00:00Z","updatedAt":"2026-11-01T10:00:00Z"},
                 {"id":"f2","position":1,"ca":{"question":"Q2","answer":"A2"},"es":{"question":"P2","answer":"R2"},
                  "createdAt":"2026-11-01T10:00:00Z","updatedAt":"2026-11-01T10:00:00Z"}]""");
    }

    @Test
    void createsAQuestionAtTheEnd() {
        assertThat(send(mvc.post().uri(ADMIN), BODY)).hasStatus(201).bodyJson().isLenientlyEqualTo("""
                {"id":"id-1","position":2,"ca":{"question":"Porteu a domicili?","answer":"Sí."},
                 "es":{"question":"¿Lleváis a domicilio?","answer":"Sí."}}""");
        assertThat(mvc.get().uri(ADMIN).header("Authorization", bearer())).hasStatusOk().bodyJson()
                .extractingPath("$[*].id").asArray().containsExactly("f1", "f2", "id-1");
    }

    @Test
    void rejectsAMissingLanguageOrBlankText() {
        assertThat(send(mvc.post().uri(ADMIN), "{\"ca\":{\"question\":\"Q\",\"answer\":\"A\"}}")).hasStatus(400)
                .bodyJson().extractingPath("$.message").isEqualTo("Invalid data");
        assertThat(send(mvc.post().uri(ADMIN), BODY.replace("\"Sí.\"}}", "\"  \"}}"))).hasStatus(400);
        assertThat(send(mvc.post().uri(ADMIN), BODY.replace("Sí.", "x".repeat(2001)))).hasStatus(400);
        assertThat(db.faqs).hasSize(2);
    }

    @Test
    void updatesAQuestion() {
        assertThat(send(mvc.put().uri(ADMIN + "/f2"), BODY)).hasStatusOk().bodyJson()
                .isLenientlyEqualTo("{\"id\":\"f2\",\"position\":1,\"ca\":{\"question\":\"Porteu a domicili?\"}}");
        assertThat(send(mvc.put().uri(ADMIN + "/nope"), BODY)).hasStatus(404);
    }

    @Test
    void reordersQuestions() {
        assertThat(send(mvc.put().uri(ADMIN + "/order"), "{\"ids\":[\"f2\",\"f1\"]}")).hasStatusOk().bodyJson()
                .extractingPath("$[*].id").asArray().containsExactly("f2", "f1");
        assertThat(send(mvc.put().uri(ADMIN + "/order"), "{\"ids\":[\"f2\"]}")).hasStatus(400);
    }

    @Test
    void deletesAQuestion() {
        assertThat(mvc.delete().uri(ADMIN + "/f1").header("Authorization", bearer())).hasStatus(204);
        assertThat(db.faqs.get("f2").position()).isZero();
        assertThat(mvc.delete().uri(ADMIN + "/f1").header("Authorization", bearer())).hasStatus(404);
    }
}
