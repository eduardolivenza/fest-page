package com.festdescans.api.adapter.out.persistence;

import com.festdescans.api.adapter.out.persistence.entity.AdminUserEntity;
import com.festdescans.api.adapter.out.persistence.jpa.AdminUserJpaRepository;
import com.festdescans.api.application.port.out.AdminUserRepository;
import com.festdescans.api.domain.admin.AdminUser;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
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
    public List<AdminUser> findAll() {
        return admins.findAll(Sort.by("createdAt", "id")).stream().map(EntityMapper::admin).toList();
    }

    @Override
    @Transactional
    public AdminUser save(AdminUser user) {
        AdminUserEntity entity = admins.findById(user.id()).orElseGet(() -> {
            AdminUserEntity created = new AdminUserEntity(user.id());
            created.setCreatedAt(EntityMapper.utc(user.createdAt()));
            return created;
        });
        entity.setEmail(user.email());
        entity.setName(user.name());
        entity.setPasswordHash(user.passwordHash());
        entity.setRole(user.role());
        entity.setUpdatedAt(EntityMapper.utc(user.updatedAt()));
        entity.setPasswordChangedAt(user.passwordChangedAt() == null ? null : EntityMapper.utc(user.passwordChangedAt()));
        return EntityMapper.admin(admins.saveAndFlush(entity));
    }

    @Override
    @Transactional
    public boolean deleteById(String id) {
        if (!admins.existsById(id)) {
            return false;
        }
        admins.deleteById(id);
        admins.flush();
        return true;
    }
}
