package com.festdescans.api.application.service;

import com.festdescans.api.application.port.in.AdminRoleRequiredException;
import com.festdescans.api.application.port.in.ManageAdminUsersUseCase;
import com.festdescans.api.application.port.in.NotOnYourselfException;
import com.festdescans.api.application.port.out.AdminUserRepository;
import com.festdescans.api.application.port.out.IdGenerator;
import com.festdescans.api.application.port.out.PasswordGenerator;
import com.festdescans.api.application.port.out.PasswordHasher;
import com.festdescans.api.application.port.out.TransactionRunner;
import com.festdescans.api.domain.admin.AdminRole;
import com.festdescans.api.domain.admin.AdminUser;
import com.festdescans.api.domain.shared.NotFoundException;
import java.time.Clock;
import java.util.List;

/**
 * User management for admins. The actor's role is read from the database on every call, so a demoted or
 * deleted admin loses these rights at once. An admin can't delete, demote or reset themselves: there is always
 * at least one admin left.
 */
public final class AdminUserService implements ManageAdminUsersUseCase {

    private final AdminUserRepository admins;
    private final PasswordHasher passwords;
    private final PasswordGenerator generator;
    private final IdGenerator ids;
    private final TransactionRunner tx;
    private final Clock clock;

    public AdminUserService(AdminUserRepository admins, PasswordHasher passwords, PasswordGenerator generator,
            IdGenerator ids, TransactionRunner tx, Clock clock) {
        this.admins = admins;
        this.passwords = passwords;
        this.generator = generator;
        this.ids = ids;
        this.tx = tx;
        this.clock = clock;
    }

    @Override
    public List<AdminUser> listUsers(String actorId) {
        requireAdmin(actorId);
        return admins.findAll();
    }

    @Override
    public CreatedUser createUser(String actorId, String email, String name, AdminRole role) {
        return tx.inTransaction(() -> {
            requireAdmin(actorId);
            String temporaryPassword = generator.generate();
            AdminUser user = AdminUser.create(ids.newId(), email, name, role, passwords.hash(temporaryPassword),
                    Timestamps.now(clock));
            AdminAuthService.requireFreeEmail(admins, user.email(), user.id());
            return new CreatedUser(admins.save(user), temporaryPassword);
        });
    }

    @Override
    public AdminUser updateUser(String actorId, String userId, String email, String name, AdminRole role) {
        return tx.inTransaction(() -> {
            requireAdmin(actorId);
            AdminUser user = requireUser(userId);
            if (actorId.equals(userId) && role != null && role != user.role()) {
                throw new NotOnYourselfException(NotOnYourselfException.Action.CHANGE_ROLE);
            }
            AdminUser updated = user.withProfile(email, name, role, Timestamps.now(clock));
            AdminAuthService.requireFreeEmail(admins, updated.email(), userId);
            return admins.save(updated);
        });
    }

    @Override
    public String resetPassword(String actorId, String userId) {
        return tx.inTransaction(() -> {
            requireAdmin(actorId);
            if (actorId.equals(userId)) {
                throw new NotOnYourselfException(NotOnYourselfException.Action.RESET_PASSWORD);
            }
            AdminUser user = requireUser(userId);
            String temporaryPassword = generator.generate();
            admins.save(user.withPassword(passwords.hash(temporaryPassword), Timestamps.now(clock)));
            return temporaryPassword;
        });
    }

    @Override
    public void deleteUser(String actorId, String userId) {
        tx.inTransaction(() -> {
            requireAdmin(actorId);
            if (actorId.equals(userId)) {
                throw new NotOnYourselfException(NotOnYourselfException.Action.DELETE);
            }
            if (!admins.deleteById(userId)) {
                throw new NotFoundException("User", userId);
            }
        });
    }

    private void requireAdmin(String actorId) {
        if (admins.findById(actorId).filter(AdminUser::isAdmin).isEmpty()) {
            throw new AdminRoleRequiredException();
        }
    }

    private AdminUser requireUser(String userId) {
        return admins.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
    }
}
