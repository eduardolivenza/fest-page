package com.festdescans.api.application.port.in;

import com.festdescans.api.domain.notification.NotificationRecipient;
import java.util.List;

/** Back-office list of the email addresses that receive every contact form message. */
public interface ManageNotificationRecipientsUseCase {

    /** Oldest first. */
    List<NotificationRecipient> listRecipients();

    /** @throws com.festdescans.api.domain.notification.RecipientAlreadyExistsException if it is already listed */
    NotificationRecipient addRecipient(String email);

    /** @throws com.festdescans.api.domain.shared.NotFoundException if there is no such recipient */
    void removeRecipient(String id);
}
