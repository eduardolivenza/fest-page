package com.festdescans.api.application.service;

import static com.festdescans.api.application.fakes.Fixtures.T0;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import com.festdescans.api.application.fakes.DirectTransactionRunner;
import com.festdescans.api.application.fakes.InMemoryDatabase;
import com.festdescans.api.application.fakes.MutableClock;
import com.festdescans.api.application.fakes.SequentialIdGenerator;
import com.festdescans.api.application.port.in.ManageFaqsUseCase.FaqTexts;
import com.festdescans.api.domain.faq.Faq;
import com.festdescans.api.domain.faq.FaqText;
import com.festdescans.api.domain.shared.InvalidDataException;
import com.festdescans.api.domain.shared.NotFoundException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

class FaqServiceTest {

    private final InMemoryDatabase db = new InMemoryDatabase();
    private final MutableClock clock = new MutableClock(T0);
    private final FaqService service =
            new FaqService(db.faqRepository, new SequentialIdGenerator(), new DirectTransactionRunner(), clock);

    private static FaqTexts texts(String n) {
        return new FaqTexts(" Pregunta " + n + " ", "Resposta " + n, "Pregunta ES " + n, "Respuesta " + n);
    }

    @Test
    void createsTrimmedQuestionsAtTheEnd() {
        Faq first = service.createFaq(texts("1"));
        Faq second = service.createFaq(texts("2"));

        assertThat(first).isEqualTo(new Faq("id-1", 0, new FaqText("Pregunta 1", "Resposta 1"),
                new FaqText("Pregunta ES 1", "Respuesta 1"), T0, T0));
        assertThat(second.position()).isEqualTo(1);
        assertThat(service.listFaqs()).extracting(Faq::id).containsExactly("id-1", "id-2");
    }

    @Test
    void requiresBothLanguages() {
        assertThatThrownBy(() -> service.createFaq(new FaqTexts("Q", "A", "  ", "R")))
                .isInstanceOf(InvalidDataException.class).hasMessageContaining("es");
        assertThatThrownBy(() -> service.createFaq(new FaqTexts("Q", null, "P", "R")))
                .isInstanceOf(InvalidDataException.class).hasMessageContaining("ca");
        assertThat(db.faqs).isEmpty();
    }

    @Test
    void updatesTheTextsKeepingThePosition() {
        service.createFaq(texts("1"));
        service.createFaq(texts("2"));
        clock.advance(Duration.ofMinutes(1));

        Faq updated = service.updateFaq("id-2", new FaqTexts("Nova", "Nova resposta", "Nueva", "Nueva respuesta"));

        assertThat(updated.position()).isEqualTo(1);
        assertThat(updated.ca()).isEqualTo(new FaqText("Nova", "Nova resposta"));
        assertThat(updated.createdAt()).isEqualTo(T0);
        assertThat(updated.updatedAt()).isEqualTo(T0.plus(Duration.ofMinutes(1)));
        assertThatThrownBy(() -> service.updateFaq("nope", texts("x"))).isInstanceOf(NotFoundException.class);
    }

    @Test
    void reordersAndRejectsIncompleteOrders() {
        service.createFaq(texts("1"));
        service.createFaq(texts("2"));
        service.createFaq(texts("3"));

        assertThat(service.reorderFaqs(List.of("id-3", "id-1", "id-2"))).extracting(Faq::id, Faq::position)
                .containsExactly(
                        tuple("id-3", 0),
                        tuple("id-1", 1),
                        tuple("id-2", 2));

        for (List<String> bad : List.of(List.of("id-1", "id-2"), List.of("id-1", "id-1", "id-2"),
                List.of("id-1", "id-2", "other"))) {
            assertThatThrownBy(() -> service.reorderFaqs(bad)).as(bad.toString())
                    .isInstanceOf(InvalidDataException.class);
        }
    }

    @Test
    void deletesAndClosesTheGap() {
        service.createFaq(texts("1"));
        service.createFaq(texts("2"));
        service.createFaq(texts("3"));

        service.deleteFaq("id-2");

        assertThat(service.listFaqs()).extracting(Faq::id, Faq::position).containsExactly(
                tuple("id-1", 0), tuple("id-3", 1));
        assertThatThrownBy(() -> service.deleteFaq("id-2")).isInstanceOf(NotFoundException.class);
    }
}
