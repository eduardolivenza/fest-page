package com.festdescans.api.application.port.in;

import com.festdescans.api.domain.faq.Faq;
import java.util.List;

/** The public site's FAQ: read by everyone, edited in the back office. */
public interface ManageFaqsUseCase {

    /** By position. */
    List<Faq> listFaqs();

    /** Added last. @throws com.festdescans.api.domain.shared.InvalidDataException if a text is missing */
    Faq createFaq(FaqTexts texts);

    /** @throws com.festdescans.api.domain.shared.NotFoundException if there is no such question */
    Faq updateFaq(String id, FaqTexts texts);

    /** @throws com.festdescans.api.domain.shared.NotFoundException if there is no such question */
    void deleteFaq(String id);

    /** @throws com.festdescans.api.domain.shared.InvalidDataException unless {@code ids} lists every question once */
    List<Faq> reorderFaqs(List<String> ids);

    /** The texts as received; the domain trims and checks them. */
    record FaqTexts(String questionCa, String answerCa, String questionEs, String answerEs) {
    }
}
