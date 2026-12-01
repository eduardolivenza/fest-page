package com.festdescans.api.adapter.out.persistence.entity;

import jakarta.persistence.Embeddable;
import java.util.Objects;

/** A row of "ProductTranslation" without its key (product id + locale, the map key in {@link ProductEntity}). */
@Embeddable
public class ProductTranslationValue {

    private String name;
    private String description;

    protected ProductTranslationValue() {
    }

    public ProductTranslationValue(String name, String description) {
        this.name = name;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ProductTranslationValue other && Objects.equals(name, other.name)
                && Objects.equals(description, other.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, description);
    }
}
