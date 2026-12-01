package com.festdescans.api.domain.admin;

import com.festdescans.api.domain.shared.InvalidDataException;

/** Rules for a new admin password. */
public final class AdminPassword {

    public static final int MIN_LENGTH = 12;
    /** Argon2 hashes any length, but a cap keeps a login from hashing megabytes. */
    public static final int MAX_LENGTH = 128;

    private AdminPassword() {
    }

    /** @throws InvalidDataException if it is too short or too long, or the same as the current one */
    public static void requireValidChange(String newPassword, String currentPassword) {
        if (newPassword == null || newPassword.length() < MIN_LENGTH || newPassword.length() > MAX_LENGTH) {
            throw new InvalidDataException(
                    "password must have " + MIN_LENGTH + " to " + MAX_LENGTH + " characters");
        }
        if (newPassword.equals(currentPassword)) {
            throw new InvalidDataException("the new password must be different from the current one");
        }
    }
}
