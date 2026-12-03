package com.festdescans.api.adapter.in.web.faq;

import com.festdescans.api.application.port.in.ManageFaqsUseCase;
import com.festdescans.api.application.port.in.ManageFaqsUseCase.FaqTexts;
import com.festdescans.api.domain.faq.FaqText;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Back office: edit the FAQ. POST and PUT take both languages, whole. */
@RestController
@RequestMapping("/api/admin/faqs")
class AdminFaqController {

    private final ManageFaqsUseCase faqs;

    AdminFaqController(ManageFaqsUseCase faqs) {
        this.faqs = faqs;
    }

    @GetMapping
    List<FaqResponse> list() {
        return faqs.listFaqs().stream().map(FaqResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    FaqResponse create(@RequestBody @Valid FaqRequest body) {
        return FaqResponse.from(faqs.createFaq(body.texts()));
    }

    @PutMapping("/{id}")
    FaqResponse update(@PathVariable String id, @RequestBody @Valid FaqRequest body) {
        return FaqResponse.from(faqs.updateFaq(id, body.texts()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String id) {
        faqs.deleteFaq(id);
    }

    @PutMapping("/order")
    List<FaqResponse> reorder(@RequestBody @Valid ReorderRequest body) {
        return faqs.reorderFaqs(body.ids()).stream().map(FaqResponse::from).toList();
    }

    record TextRequest(
            @NotBlank @Size(max = FaqText.MAX_QUESTION) String question,
            @NotBlank @Size(max = FaqText.MAX_ANSWER) String answer) {
    }

    record FaqRequest(@NotNull @Valid TextRequest ca, @NotNull @Valid TextRequest es) {

        FaqTexts texts() {
            return new FaqTexts(ca.question(), ca.answer(), es.question(), es.answer());
        }
    }

    record ReorderRequest(@NotNull @Size(max = 100) List<@NotNull String> ids) {
    }
}
