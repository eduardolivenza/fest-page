package com.festdescans.api.adapter.out.persistence;

import com.festdescans.api.adapter.out.persistence.entity.FaqEntity;
import com.festdescans.api.adapter.out.persistence.jpa.FaqJpaRepository;
import com.festdescans.api.application.port.out.FaqRepository;
import com.festdescans.api.domain.faq.Faq;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
class FaqPersistenceAdapter implements FaqRepository {

    private final FaqJpaRepository faqs;

    FaqPersistenceAdapter(FaqJpaRepository faqs) {
        this.faqs = faqs;
    }

    @Override
    public List<Faq> findAll() {
        return faqs.findAllByOrderByPositionAscCreatedAtAsc().stream().map(EntityMapper::faq).toList();
    }

    @Override
    public Optional<Faq> findById(String id) {
        return faqs.findById(id).map(EntityMapper::faq);
    }

    @Override
    @Transactional
    public Faq save(Faq faq) {
        return EntityMapper.faq(faqs.saveAndFlush(entity(faq)));
    }

    @Override
    @Transactional
    public void saveAll(List<Faq> list) {
        faqs.saveAllAndFlush(list.stream().map(FaqPersistenceAdapter::entity).toList());
    }

    @Override
    @Transactional
    public boolean deleteById(String id) {
        if (!faqs.existsById(id)) {
            return false;
        }
        faqs.deleteById(id);
        faqs.flush();
        return true;
    }

    private static FaqEntity entity(Faq f) {
        return new FaqEntity(f.id(), f.position(), f.ca().question(), f.ca().answer(), f.es().question(),
                f.es().answer(), EntityMapper.utc(f.createdAt()), EntityMapper.utc(f.updatedAt()));
    }
}
