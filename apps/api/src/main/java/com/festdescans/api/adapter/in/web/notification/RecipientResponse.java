package com.festdescans.api.adapter.in.web.notification;

import com.festdescans.api.domain.notification.NotificationRecipient;
import java.time.Instant;

public record RecipientResponse(String id, String email, Instant createdAt) {

    static RecipientResponse from(NotificationRecipient r) {
        return new RecipientResponse(r.id(), r.email(), r.createdAt());
    }
}
