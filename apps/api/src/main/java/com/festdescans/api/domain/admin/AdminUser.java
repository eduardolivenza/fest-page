package com.festdescans.api.domain.admin;

import com.festdescans.api.domain.shared.InvalidDataException;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * A back-office user. {@code passwordHash} is an Argon2id PHC string and never leaves the api.
 * {@code passwordChangedAt} (null if never changed in the back office): login tokens issued before it are no
 * longer accepted.
 */
public record AdminUser(
        String id, String email, String passwordHash, String name, Instant createdAt, Instant updatedAt,
        AdminRole role, Instant passwordChangedAt) {

    public static final int MAX_NAME_LENGTH = 100;
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    public AdminUser {
        Objects.requireNonNull(id, "id");
        role = role == null ? AdminRole.ADMIN : role;
    }

    /** An admin with role ADMIN whose password was never changed in the back office (tests, old rows). */
    public AdminUser(String id, String email, String passwordHash, String name, Instant createdAt, Instant updatedAt) {
        this(id, email, passwordHash, name, createdAt, updatedAt, AdminRole.ADMIN, null);
    }

    public static AdminUser create(String id, String email, String name, AdminRole role, String passwordHash,
            Instant now) {
        return new AdminUser(id, requireEmail(email), passwordHash, requireName(name), now, now,
                Objects.requireNonNull(role, "role"), now);
    }

    public boolean isAdmin() {
        return role == AdminRole.ADMIN;
    }

    /** Null arguments are left unchanged. */
    public AdminUser withProfile(String newEmail, String newName, AdminRole newRole, Instant now) {
        return new AdminUser(id, newEmail != null ? requireEmail(newEmail) : email, passwordHash,
                newName != null ? requireName(newName) : name, createdAt, now, newRole != null ? newRole : role,
                passwordChangedAt);
    }

    /** Also ends every session opened with the old password. */
    public AdminUser withPassword(String newPasswordHash, Instant now) {
        return new AdminUser(id, email, newPasswordHash, name, createdAt, now, role, now);
    }

    /** Lower-cased and trimmed, as stored (login compares it as stored). */
    public static String requireEmail(String email) {
        String normalised = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(normalised).matches() || normalised.length() > 254) {
            throw new InvalidDataException("invalid email");
        }
        return normalised;
    }

    private static String requireName(String name) {
        String stripped = name == null ? "" : name.strip();
        if (stripped.isEmpty() || stripped.length() > MAX_NAME_LENGTH) {
            throw new InvalidDataException("name must have 1 to " + MAX_NAME_LENGTH + " characters");
        }
        return stripped;
    }

    @Override
    public String toString() {
        return "AdminUser[id=" + id + ", email=" + email + ", name=" + name + ", role=" + role + "]";
    }
}
