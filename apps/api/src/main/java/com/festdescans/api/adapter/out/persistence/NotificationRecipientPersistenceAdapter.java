package com.festdescans.api.adapter.out.persistence;

import com.festdescans.api.adapter.out.persistence.entity.NotificationRecipientEntity;
import com.festdescans.api.adapter.out.persistence.jpa.NotificationRecipientJpaRepository;
import com.festdescans.api.application.port.out.NotificationRecipientRepository;
import com.festdescans.api.domain.notification.NotificationRecipient;
import com.festdescans.api.domain.notification.RecipientAlreadyExistsException;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
class NotificationRecipientPersistenceAdapter implements NotificationRecipientRepository {

    private final NotificationRecipientJpaRepository recipients;

    NotificationRecipientPersistenceAdapter(NotificationRecipientJpaRepository recipients) {
        this.recipients = recipients;
    }

    @Override
    public List<NotificationRecipient> findAll() {
        return recipients.findAllByOrderByCreatedAtAscIdAsc().stream().map(EntityMapper::recipient).toList();
    }

    @Override
    public boolean existsByEmail(String email) {
        return recipients.existsByEmail(email);
    }

    @Override
    @Transactional
    public NotificationRecipient save(NotificationRecipient recipient) {
        try {
            return EntityMapper.recipient(recipients.saveAndFlush(new NotificationRecipientEntity(recipient.id(),
                    recipient.email(), EntityMapper.utc(recipient.createdAt()))));
        } catch (DataIntegrityViolationException e) {
            // Two admins adding the same address at once: the unique index wins.
            throw new RecipientAlreadyExistsException(recipient.email());
        }
    }

    @Override
    @Transactional
    public boolean deleteById(String id) {
        if (!recipients.existsById(id)) {
            return false;
        }
        recipients.deleteById(id);
        return true;
    }
}
