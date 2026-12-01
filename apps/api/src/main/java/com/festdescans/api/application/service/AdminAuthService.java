package com.festdescans.api.application.service;

import com.festdescans.api.application.port.in.AuthenticateAdminUseCase;
import com.festdescans.api.application.port.in.ChangeAdminPasswordUseCase;
import com.festdescans.api.application.port.in.InvalidCredentialsException;
import com.festdescans.api.application.port.in.WrongPasswordException;
import com.festdescans.api.application.port.out.AdminUserRepository;
import com.festdescans.api.application.port.out.PasswordHasher;
import com.festdescans.api.domain.admin.AdminPassword;
import com.festdescans.api.domain.admin.AdminUser;
import java.time.Clock;
import java.util.Optional;

public final class AdminAuthService implements AuthenticateAdminUseCase, ChangeAdminPasswordUseCase {

    private final AdminUserRepository admins;
    private final PasswordHasher passwords;
    private final Clock clock;

    public AdminAuthService(AdminUserRepository admins, PasswordHasher passwords, Clock clock) {
        this.admins = admins;
        this.passwords = passwords;
        this.clock = clock;
    }

    @Override
    public AdminUser authenticate(String email, String password) {
        return admins.findByEmail(email)
                .filter(admin -> passwords.matches(password, admin.passwordHash()))
                .orElseThrow(InvalidCredentialsException::new);
    }

    @Override
    public Optional<AdminUser> findAdmin(String id) {
        return admins.findById(id);
    }

    @Override
    public void changePassword(String adminId, String currentPassword, String newPassword) {
        AdminUser admin = admins.findById(adminId).orElseThrow(InvalidCredentialsException::new);
        if (!passwords.matches(currentPassword, admin.passwordHash())) {
            throw new WrongPasswordException();
        }
        AdminPassword.requireValidChange(newPassword, currentPassword);
        admins.updatePassword(adminId, passwords.hash(newPassword), Timestamps.now(clock));
    }
}
