package com.festdescans.api.application.service;

import com.festdescans.api.application.port.in.ManageFaqsUseCase;
import com.festdescans.api.application.port.out.FaqRepository;
import com.festdescans.api.application.port.out.IdGenerator;
import com.festdescans.api.application.port.out.TransactionRunner;
import com.festdescans.api.domain.faq.Faq;
import com.festdescans.api.domain.faq.FaqText;
import com.festdescans.api.domain.shared.NotFoundException;
import java.time.Clock;
import java.util.List;

public final class FaqService implements ManageFaqsUseCase {

    private final FaqRepository faqs;
    private final IdGenerator ids;
    private final TransactionRunner tx;
    private final Clock clock;

    public FaqService(FaqRepository faqs, IdGenerator ids, TransactionRunner tx, Clock clock) {
        this.faqs = faqs;
        this.ids = ids;
        this.tx = tx;
        this.clock = clock;
    }

    @Override
    public List<Faq> listFaqs() {
        return faqs.findAll();
    }

    @Override
    public Faq createFaq(FaqTexts texts) {
        FaqText ca = FaqText.of("ca", texts.questionCa(), texts.answerCa());
        FaqText es = FaqText.of("es", texts.questionEs(), texts.answerEs());
        return tx.inTransaction(() ->
                faqs.save(Faq.create(ids.newId(), ca, es, faqs.findAll().size(), Timestamps.now(clock))));
    }

    @Override
    public Faq updateFaq(String id, FaqTexts texts) {
        FaqText ca = FaqText.of("ca", texts.questionCa(), texts.answerCa());
        FaqText es = FaqText.of("es", texts.questionEs(), texts.answerEs());
        return tx.inTransaction(() -> faqs.save(require(id).withTexts(ca, es, Timestamps.now(clock))));
    }

    @Override
    public void deleteFaq(String id) {
        tx.inTransaction(() -> {
            if (!faqs.deleteById(id)) {
                throw new NotFoundException("Faq", id);
            }
            faqs.saveAll(Faq.renumbered(faqs.findAll(), Timestamps.now(clock)));
        });
    }

    @Override
    public List<Faq> reorderFaqs(List<String> order) {
        return tx.inTransaction(() -> {
            faqs.saveAll(Faq.ordered(faqs.findAll(), order, Timestamps.now(clock)));
            return faqs.findAll();
        });
    }

    private Faq require(String id) {
        return faqs.findById(id).orElseThrow(() -> new NotFoundException("Faq", id));
    }
}
