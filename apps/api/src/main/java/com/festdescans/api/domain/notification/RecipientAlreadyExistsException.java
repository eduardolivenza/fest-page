package com.festdescans.api.domain.notification;

import com.festdescans.api.domain.shared.DomainException;

public final class RecipientAlreadyExistsException extends DomainException {

    public RecipientAlreadyExistsException(String email) {
        super("Recipient " + email + " already exists");
    }
}
