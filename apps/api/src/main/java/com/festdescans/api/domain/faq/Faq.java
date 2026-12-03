package com.festdescans.api.domain.faq;

import com.festdescans.api.domain.shared.InvalidDataException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * A question of the public site's FAQ (home page, structured data, llms.txt), in Catalan and Spanish.
 * {@code position} orders them: 0 first, no gaps.
 */
public record Faq(String id, int position, FaqText ca, FaqText es, Instant createdAt, Instant updatedAt) {

    /** A new question, after the {@code existing} ones. */
    public static Faq create(String id, FaqText ca, FaqText es, int existing, Instant now) {
        return new Faq(id, existing, ca, es, now, now);
    }

    public Faq withTexts(FaqText newCa, FaqText newEs, Instant now) {
        return new Faq(id, position, newCa, newEs, createdAt, now);
    }

    private Faq at(int newPosition, Instant now) {
        return newPosition == position ? this : new Faq(id, newPosition, ca, es, createdAt, now);
    }

    /**
     * The questions in the order of {@code ids}, renumbered from 0.
     *
     * @throws InvalidDataException unless {@code ids} lists every question exactly once
     */
    public static List<Faq> ordered(List<Faq> all, List<String> ids, Instant now) {
        if (ids == null || ids.size() != all.size() || new HashSet<>(ids).size() != all.size()) {
            throw new InvalidDataException("ids must list every question once");
        }
        List<Faq> result = new ArrayList<>();
        for (int i = 0; i < ids.size(); i++) {
            String wanted = ids.get(i);
            Faq faq = all.stream().filter(f -> f.id().equals(wanted)).findFirst()
                    .orElseThrow(() -> new InvalidDataException("ids must list every question once"));
            result.add(faq.at(i, now));
        }
        return result;
    }

    /** {@code remaining} (in order) renumbered from 0, after one was removed. */
    public static List<Faq> renumbered(List<Faq> remaining, Instant now) {
        List<Faq> result = new ArrayList<>();
        for (int i = 0; i < remaining.size(); i++) {
            result.add(remaining.get(i).at(i, now));
        }
        return result;
    }
}
