package com.festdescans.api.application.port.in;

import com.festdescans.api.domain.admin.AdminUser;

/** Any logged-in user (ADMIN or USER) manages their own account. Both actions need the current password. */
public interface ManageOwnAccountUseCase {

    /**
     * Also ends the user's other sessions (tokens issued before the change).
     *
     * @return the updated user, to issue a new token
     * @throws WrongPasswordException if {@code currentPassword} is not the user's password
     * @throws InvalidCredentialsException if the user no longer exists (the token outlived the user)
     * @throws com.festdescans.api.domain.shared.InvalidDataException if the new password is too weak or unchanged
     */
    AdminUser changePassword(String userId, String currentPassword, String newPassword);

    /**
     * Changes the user's own email and/or name (null = unchanged).
     *
     * @throws WrongPasswordException if {@code currentPassword} is not the user's password
     * @throws com.festdescans.api.domain.admin.EmailAlreadyUsedException if the email is taken
     */
    AdminUser updateProfile(String userId, String currentPassword, String email, String name);
}
