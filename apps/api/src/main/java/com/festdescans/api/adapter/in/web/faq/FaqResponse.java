package com.festdescans.api.adapter.in.web.faq;

import com.festdescans.api.domain.faq.Faq;
import java.time.Instant;

/** Same shape as {@code Faq} in packages/types. */
public record FaqResponse(String id, int position, Text ca, Text es, Instant createdAt, Instant updatedAt) {

    public record Text(String question, String answer) {
    }

    static FaqResponse from(Faq f) {
        return new FaqResponse(f.id(), f.position(), new Text(f.ca().question(), f.ca().answer()),
                new Text(f.es().question(), f.es().answer()), f.createdAt(), f.updatedAt());
    }
}
