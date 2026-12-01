package com.festdescans.api.application.port.in;

import com.festdescans.api.domain.admin.AdminRole;
import com.festdescans.api.domain.admin.AdminUser;
import java.util.List;

/**
 * Back-office user management. {@code actorId} is the logged-in user; every method requires role ADMIN.
 *
 * @throws AdminRoleRequiredException (all methods) if the actor is not an admin (or no longer exists)
 */
public interface ManageAdminUsersUseCase {

    record CreatedUser(AdminUser user, String temporaryPassword) {
    }

    /** Oldest first. */
    List<AdminUser> listUsers(String actorId);

    /**
     * Creates a user with a generated temporary password, returned once (the user changes it in Mi cuenta).
     *
     * @throws com.festdescans.api.domain.admin.EmailAlreadyUsedException if the email is taken
     */
    CreatedUser createUser(String actorId, String email, String name, AdminRole role);

    /**
     * Null arguments are left unchanged.
     *
     * @throws com.festdescans.api.domain.shared.NotFoundException if there is no such user
     * @throws com.festdescans.api.domain.admin.EmailAlreadyUsedException if the new email is taken
     * @throws NotOnYourselfException when changing the actor's own role
     */
    AdminUser updateUser(String actorId, String userId, String email, String name, AdminRole role);

    /**
     * Sets a generated temporary password (returned once) and ends the user's sessions.
     *
     * @throws NotOnYourselfException for the actor's own user (use Mi cuenta)
     */
    String resetPassword(String actorId, String userId);

    /** @throws NotOnYourselfException for the actor's own user */
    void deleteUser(String actorId, String userId);
}
