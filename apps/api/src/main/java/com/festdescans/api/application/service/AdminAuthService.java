package com.festdescans.api.application.service;

import com.festdescans.api.application.port.in.AuthenticateAdminUseCase;
import com.festdescans.api.application.port.in.InvalidCredentialsException;
import com.festdescans.api.application.port.in.ManageOwnAccountUseCase;
import com.festdescans.api.application.port.in.WrongPasswordException;
import com.festdescans.api.application.port.out.AdminUserRepository;
import com.festdescans.api.application.port.out.PasswordHasher;
import com.festdescans.api.domain.admin.AdminPassword;
import com.festdescans.api.domain.admin.AdminUser;
import com.festdescans.api.domain.admin.EmailAlreadyUsedException;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;

/** Login and each user's own account. User management (admins only) is {@link AdminUserService}. */
public final class AdminAuthService implements AuthenticateAdminUseCase, ManageOwnAccountUseCase {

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
        String normalised = email == null ? "" : email.strip().toLowerCase(Locale.ROOT);
        return admins.findByEmail(normalised)
                .filter(admin -> passwords.matches(password, admin.passwordHash()))
                .orElseThrow(InvalidCredentialsException::new);
    }

    @Override
    public Optional<AdminUser> findAdmin(String id) {
        return admins.findById(id);
    }

    @Override
    public AdminUser changePassword(String userId, String currentPassword, String newPassword) {
        AdminUser user = requireCurrentPassword(userId, currentPassword);
        AdminPassword.requireValidChange(newPassword, currentPassword);
        return admins.save(user.withPassword(passwords.hash(newPassword), Timestamps.now(clock)));
    }

    @Override
    public AdminUser updateProfile(String userId, String currentPassword, String email, String name) {
        AdminUser user = requireCurrentPassword(userId, currentPassword);
        AdminUser updated = user.withProfile(email, name, null, Timestamps.now(clock));
        requireFreeEmail(admins, updated.email(), userId);
        return admins.save(updated);
    }

    private AdminUser requireCurrentPassword(String userId, String currentPassword) {
        AdminUser user = admins.findById(userId).orElseThrow(InvalidCredentialsException::new);
        if (!passwords.matches(currentPassword, user.passwordHash())) {
            throw new WrongPasswordException();
        }
        return user;
    }

    static void requireFreeEmail(AdminUserRepository admins, String email, String ownerId) {
        admins.findByEmail(email)
                .filter(other -> !other.id().equals(ownerId))
                .ifPresent(other -> {
                    throw new EmailAlreadyUsedException();
                });
    }
}
