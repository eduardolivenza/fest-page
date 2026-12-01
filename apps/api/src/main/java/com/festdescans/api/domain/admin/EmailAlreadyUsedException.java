package com.festdescans.api.domain.admin;

import com.festdescans.api.domain.shared.DomainException;

public final class EmailAlreadyUsedException extends DomainException {

    public EmailAlreadyUsedException() {
        super("Email already used by another user");
    }
}
