package com.festdescans.api.adapter.in.web.faq;

import com.festdescans.api.application.port.in.ManageFaqsUseCase;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The FAQ for the public site (home page, structured data, llms.txt). A short list: not paginated. */
@RestController
@RequestMapping("/api/faqs")
class FaqController {

    private final ManageFaqsUseCase faqs;

    FaqController(ManageFaqsUseCase faqs) {
        this.faqs = faqs;
    }

    @GetMapping
    List<FaqResponse> list() {
        return faqs.listFaqs().stream().map(FaqResponse::from).toList();
    }
}
