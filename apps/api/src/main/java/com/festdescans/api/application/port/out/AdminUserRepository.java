package com.festdescans.api.application.port.out;

import com.festdescans.api.domain.admin.AdminUser;
import java.time.Instant;
import java.util.Optional;

public interface AdminUserRepository {

    Optional<AdminUser> findByEmail(String email);

    Optional<AdminUser> findById(String id);

    /** Replaces the admin's password hash. */
    void updatePassword(String id, String passwordHash, Instant updatedAt);
}
