package com.festdescans.api.domain.notification;

import com.festdescans.api.domain.shared.InvalidDataException;
import java.time.Instant;
import java.util.Locale;

/** An email address that receives a copy of every message sent from the public contact form. */
public record NotificationRecipient(String id, String email, Instant createdAt) {

    /** Trimmed and lower-cased, so the same mailbox cannot be added twice with different case. */
    public static NotificationRecipient add(String id, String email, Instant now) {
        String normalized = normalize(email);
        if (normalized.isEmpty()) {
            throw new InvalidDataException("email is required");
        }
        return new NotificationRecipient(id, normalized, now);
    }

    public static String normalize(String email) {
        return email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
    }
}
