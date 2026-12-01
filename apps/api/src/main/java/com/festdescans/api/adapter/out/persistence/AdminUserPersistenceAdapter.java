package com.festdescans.api.adapter.out.persistence;

import com.festdescans.api.adapter.out.persistence.jpa.AdminUserJpaRepository;
import com.festdescans.api.application.port.out.AdminUserRepository;
import com.festdescans.api.domain.admin.AdminUser;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
class AdminUserPersistenceAdapter implements AdminUserRepository {

    private final AdminUserJpaRepository admins;

    AdminUserPersistenceAdapter(AdminUserJpaRepository admins) {
        this.admins = admins;
    }

    @Override
    public Optional<AdminUser> findByEmail(String email) {
        return admins.findByEmail(email).map(EntityMapper::admin);
    }

    @Override
    public Optional<AdminUser> findById(String id) {
        return admins.findById(id).map(EntityMapper::admin);
    }

    @Override
    @Transactional
    public void updatePassword(String id, String passwordHash, Instant updatedAt) {
        var admin = admins.findById(id).orElseThrow(() -> new IllegalStateException("No admin " + id));
        admin.setPasswordHash(passwordHash);
        admin.setUpdatedAt(EntityMapper.utc(updatedAt));
        admins.flush();
    }
}
