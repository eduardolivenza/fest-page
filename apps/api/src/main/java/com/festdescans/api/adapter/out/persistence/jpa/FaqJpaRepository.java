package com.festdescans.api.adapter.out.persistence.jpa;

import com.festdescans.api.adapter.out.persistence.entity.FaqEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaqJpaRepository extends JpaRepository<FaqEntity, String> {

    List<FaqEntity> findAllByOrderByPositionAscCreatedAtAsc();
}
