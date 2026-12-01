package com.festdescans.api.application.port.in;

/** Only users with role ADMIN may manage back-office users. */
public final class AdminRoleRequiredException extends RuntimeException {

    public AdminRoleRequiredException() {
        super("Admin role required");
    }
}
