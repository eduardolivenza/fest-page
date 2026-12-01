package com.festdescans.api.adapter.out.password;

import com.festdescans.api.application.port.out.PasswordGenerator;
import java.security.SecureRandom;

/**
 * Temporary passwords like {@code k7Rm-q2Xw-Hp9c-Tz4n}: 16 random characters (about 93 bits) from an alphabet
 * without look-alikes (0/O, 1/l/I), in groups of 4 so they are easy to read out or type.
 */
public final class RandomPasswordGenerator implements PasswordGenerator {

    static final String ALPHABET = "abcdefghijkmnpqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final SecureRandom random = new SecureRandom();

    @Override
    public String generate() {
        StringBuilder password = new StringBuilder(19);
        for (int i = 0; i < 16; i++) {
            if (i > 0 && i % 4 == 0) {
                password.append('-');
            }
            password.append(ALPHABET.charAt(random.nextInt(ALPHABET.length())));
        }
        return password.toString();
    }
}
