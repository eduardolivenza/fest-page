package com.festdescans.api.adapter.out.persistence;

import com.festdescans.api.domain.product.ProductTranslation;
import java.util.Map;
import java.util.stream.Collectors;
import com.festdescans.api.adapter.out.persistence.entity.AdminUserEntity;
import com.festdescans.api.adapter.out.persistence.entity.ContactRequestEntity;
import com.festdescans.api.adapter.out.persistence.entity.FaqEntity;
import com.festdescans.api.adapter.out.persistence.entity.NotificationRecipientEntity;
import com.festdescans.api.adapter.out.persistence.entity.ProductEntity;
import com.festdescans.api.domain.admin.AdminUser;
import com.festdescans.api.domain.contact.ContactRequest;
import com.festdescans.api.domain.faq.Faq;
import com.festdescans.api.domain.faq.FaqText;
import com.festdescans.api.domain.notification.NotificationRecipient;
import com.festdescans.api.domain.product.Product;
import com.festdescans.api.domain.product.ProductImage;
import com.festdescans.api.domain.product.ProductSize;
import com.festdescans.api.domain.shared.Page;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.function.Function;

/** Entity -> domain record conversions. Columns are TIMESTAMP without time zone holding UTC (as Prisma wrote them). */
final class EntityMapper {

    private EntityMapper() {
    }

    static Instant instant(LocalDateTime utc) {
        return utc == null ? null : utc.toInstant(ZoneOffset.UTC);
    }

    static LocalDateTime utc(Instant instant) {
        return instant == null ? null : LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }

    static <E, D> Page<D> page(org.springframework.data.domain.Page<E> page, int pageNumber,
            Function<E, D> mapper) {
        return new Page<>(page.getContent().stream().map(mapper).toList(), page.getTotalElements(), pageNumber,
                page.getSize());
    }

    static Product product(ProductEntity e) {
        return new Product(
                e.getId(),
                e.getName(),
                e.getSlug(),
                e.getDescription(),
                e.getPrice(),
                e.getCategory(),
                e.isFeatured(),
                e.getImages().stream()
                        .map(i -> new ProductImage(i.getId(), i.getUrl(), i.getAlt(), i.getPosition(), e.getId()))
                        .toList(),
                e.getSizes().stream()
                        .map(s -> new ProductSize(s.getId(), s.getWidth(), s.getLength(), s.getPrice(), e.getId()))
                        .toList(),
                instant(e.getCreatedAt()),
                instant(e.getUpdatedAt()),
                e.getTranslations().entrySet().stream().collect(Collectors.toMap(Map.Entry::getKey,
                        t -> new ProductTranslation(t.getValue().getName(), t.getValue().getDescription()))));
    }

    static ContactRequest contact(ContactRequestEntity e) {
        return new ContactRequest(e.getId(), e.getName(), e.getEmail(), e.getPhone(), e.getMessage(), e.isRead(),
                instant(e.getCreatedAt()));
    }

    static NotificationRecipient recipient(NotificationRecipientEntity e) {
        return new NotificationRecipient(e.getId(), e.getEmail(), instant(e.getCreatedAt()));
    }

    static Faq faq(FaqEntity e) {
        return new Faq(e.getId(), e.getPosition(), new FaqText(e.getQuestionCa(), e.getAnswerCa()),
                new FaqText(e.getQuestionEs(), e.getAnswerEs()), instant(e.getCreatedAt()), instant(e.getUpdatedAt()));
    }

    static AdminUser admin(AdminUserEntity e) {
        return new AdminUser(e.getId(), e.getEmail(), e.getPasswordHash(), e.getName(), instant(e.getCreatedAt()),
                instant(e.getUpdatedAt()), e.getRole(),
                e.getPasswordChangedAt() == null ? null : instant(e.getPasswordChangedAt()));
    }
}
