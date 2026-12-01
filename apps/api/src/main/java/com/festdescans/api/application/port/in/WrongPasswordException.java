package com.festdescans.api.application.port.in;

/** The current password given to confirm a change is wrong (not a login failure: the admin stays logged in). */
public final class WrongPasswordException extends RuntimeException {

    public WrongPasswordException() {
        super("Current password is wrong");
    }
}
