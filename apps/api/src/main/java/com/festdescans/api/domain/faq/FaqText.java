package com.festdescans.api.domain.faq;

import com.festdescans.api.domain.shared.InvalidDataException;

/** A question and its answer in one language. Both required, trimmed. */
public record FaqText(String question, String answer) {

    public static final int MAX_QUESTION = 300;
    public static final int MAX_ANSWER = 2000;

    /** @throws InvalidDataException if a text is blank or too long ({@code language} names it in the message) */
    public static FaqText of(String language, String question, String answer) {
        String q = question == null ? "" : question.strip();
        String a = answer == null ? "" : answer.strip();
        if (q.isEmpty() || a.isEmpty()) {
            throw new InvalidDataException(language + ": question and answer are required");
        }
        if (q.length() > MAX_QUESTION || a.length() > MAX_ANSWER) {
            throw new InvalidDataException(language + ": question or answer too long");
        }
        return new FaqText(q, a);
    }
}
