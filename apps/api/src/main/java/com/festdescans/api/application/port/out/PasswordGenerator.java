package com.festdescans.api.application.port.out;

/** Strong random temporary passwords, for new users and password resets. */
@FunctionalInterface
public interface PasswordGenerator {

    String generate();
}
