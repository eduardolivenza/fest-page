package com.festdescans.api.application.port.out;

/** Verifies and creates password hashes (Argon2id PHC strings). */
public interface PasswordHasher extends PasswordVerifier {

    /** A new hash of {@code rawPassword} with a fresh random salt. */
    String hash(String rawPassword);
}
