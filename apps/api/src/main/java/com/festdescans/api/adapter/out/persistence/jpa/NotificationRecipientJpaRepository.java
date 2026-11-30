package com.festdescans.api.adapter.out.persistence.jpa;

import com.festdescans.api.adapter.out.persistence.entity.NotificationRecipientEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRecipientJpaRepository extends JpaRepository<NotificationRecipientEntity, String> {

    List<NotificationRecipientEntity> findAllByOrderByCreatedAtAscIdAsc();

    boolean existsByEmail(String email);
}
