package com.festdescans.api.domain.product;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Data for a new product. {@code sizes} and {@code translations} may be null (none). */
public record ProductDraft(
        String name,
        String slug,
        String description,
        BigDecimal price,
        ProductCategory category,
        boolean featured,
        List<NewProductSize> sizes,
        Map<String, ProductTranslation> translations) {

    /** Without translations. */
    public ProductDraft(String name, String slug, String description, BigDecimal price, ProductCategory category,
            boolean featured, List<NewProductSize> sizes) {
        this(name, slug, description, price, category, featured, sizes, null);
    }
}
