package com.festdescans.api.application.port.out;

import com.festdescans.api.domain.admin.AdminUser;
import java.util.List;
import java.util.Optional;

public interface AdminUserRepository {

    /** {@code email} as stored (lower case). */
    Optional<AdminUser> findByEmail(String email);

    Optional<AdminUser> findById(String id);

    /** Oldest first. */
    List<AdminUser> findAll();

    /** Inserts or updates. */
    AdminUser save(AdminUser user);

    /** @return false if there was no such user */
    boolean deleteById(String id);
}
