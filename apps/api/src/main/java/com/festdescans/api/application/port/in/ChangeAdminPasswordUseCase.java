package com.festdescans.api.application.port.in;

/** An admin changes their own password from the back office. */
public interface ChangeAdminPasswordUseCase {

    /**
     * @throws WrongPasswordException if {@code currentPassword} is not the admin's password
     * @throws InvalidCredentialsException if the admin no longer exists (the token outlived the user)
     * @throws com.festdescans.api.domain.shared.InvalidDataException if the new password is too weak or unchanged
     */
    void changePassword(String adminId, String currentPassword, String newPassword);
}
