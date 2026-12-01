package com.festdescans.api.domain.product;

/**
 * A product's name and description in another language than the base text ({@link Product#BASE_LOCALE}).
 * Either may be null: the site then shows the base text.
 */
public record ProductTranslation(String name, String description) {
}
