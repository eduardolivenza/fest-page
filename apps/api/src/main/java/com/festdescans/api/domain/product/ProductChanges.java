package com.festdescans.api.domain.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Partial update: a null field is left unchanged. A non-null {@code sizes} replaces all sizes
 * (an empty list removes them), a non-null {@code translations} replaces all translations.
 */
public record ProductChanges(
        String name,
        String slug,
        String description,
        BigDecimal price,
        ProductCategory category,
        Boolean featured,
        List<NewProductSize> sizes,
        Map<String, ProductTranslation> translations) {

    /** Without translation changes. */
    public ProductChanges(String name, String slug, String description, BigDecimal price, ProductCategory category,
            Boolean featured, List<NewProductSize> sizes) {
        this(name, slug, description, price, category, featured, sizes, null);
    }
}
