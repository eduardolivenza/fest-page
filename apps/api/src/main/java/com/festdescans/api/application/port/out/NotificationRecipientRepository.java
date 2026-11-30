package com.festdescans.api.application.port.out;

import com.festdescans.api.domain.notification.NotificationRecipient;
import java.util.List;

public interface NotificationRecipientRepository {

    /** Oldest first. */
    List<NotificationRecipient> findAll();

    boolean existsByEmail(String email);

    /** @throws com.festdescans.api.domain.notification.RecipientAlreadyExistsException if the email is taken */
    NotificationRecipient save(NotificationRecipient recipient);

    /** @return false if there was no such recipient */
    boolean deleteById(String id);
}
