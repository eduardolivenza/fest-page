package com.festdescans.api.application.port.in;

/** An admin tried a user-management action on their own account (which would risk locking themselves out). */
public final class NotOnYourselfException extends RuntimeException {

    public enum Action { DELETE, CHANGE_ROLE, RESET_PASSWORD }

    private final Action action;

    public NotOnYourselfException(Action action) {
        super("Not allowed on your own user: " + action);
        this.action = action;
    }

    public Action action() {
        return action;
    }
}
