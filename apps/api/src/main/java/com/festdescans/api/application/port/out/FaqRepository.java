package com.festdescans.api.application.port.out;

import com.festdescans.api.domain.faq.Faq;
import java.util.List;
import java.util.Optional;

public interface FaqRepository {

    /** By position. */
    List<Faq> findAll();

    Optional<Faq> findById(String id);

    Faq save(Faq faq);

    void saveAll(List<Faq> faqs);

    /** @return false if there was no such question */
    boolean deleteById(String id);
}
