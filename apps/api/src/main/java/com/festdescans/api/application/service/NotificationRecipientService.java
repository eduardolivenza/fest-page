package com.festdescans.api.application.service;

import com.festdescans.api.application.port.in.ManageNotificationRecipientsUseCase;
import com.festdescans.api.application.port.out.IdGenerator;
import com.festdescans.api.application.port.out.NotificationRecipientRepository;
import com.festdescans.api.domain.notification.NotificationRecipient;
import com.festdescans.api.domain.notification.RecipientAlreadyExistsException;
import com.festdescans.api.domain.shared.NotFoundException;
import java.time.Clock;
import java.util.List;

public final class NotificationRecipientService implements ManageNotificationRecipientsUseCase {

    private final NotificationRecipientRepository recipients;
    private final IdGenerator ids;
    private final Clock clock;

    public NotificationRecipientService(NotificationRecipientRepository recipients, IdGenerator ids, Clock clock) {
        this.recipients = recipients;
        this.ids = ids;
        this.clock = clock;
    }

    @Override
    public List<NotificationRecipient> listRecipients() {
        return recipients.findAll();
    }

    @Override
    public NotificationRecipient addRecipient(String email) {
        NotificationRecipient recipient = NotificationRecipient.add(ids.newId(), email, Timestamps.now(clock));
        if (recipients.existsByEmail(recipient.email())) {
            throw new RecipientAlreadyExistsException(recipient.email());
        }
        return recipients.save(recipient);
    }

    @Override
    public void removeRecipient(String id) {
        if (!recipients.deleteById(id)) {
            throw new NotFoundException("NotificationRecipient", id);
        }
    }
}
