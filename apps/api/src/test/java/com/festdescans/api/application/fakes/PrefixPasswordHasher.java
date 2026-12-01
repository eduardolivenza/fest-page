package com.festdescans.api.application.fakes;

import com.festdescans.api.application.port.out.PasswordHasher;

/** "hash:" + password: readable in tests. The real Argon2 one is tested in Argon2PasswordHasherTest. */
public final class PrefixPasswordHasher implements PasswordHasher {

    @Override
    public boolean matches(String rawPassword, String passwordHash) {
        return passwordHash != null && passwordHash.equals(hash(rawPassword));
    }

    @Override
    public String hash(String rawPassword) {
        return "hash:" + rawPassword;
    }
}
