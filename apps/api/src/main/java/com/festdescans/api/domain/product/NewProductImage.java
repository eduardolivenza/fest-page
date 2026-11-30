package com.festdescans.api.domain.product;

import java.util.Objects;

/** A picture uploaded for a product: its bytes and an optional alt text. */
public record NewProductImage(byte[] content, String alt) {

    public NewProductImage {
        Objects.requireNonNull(content, "content");
    }
}
