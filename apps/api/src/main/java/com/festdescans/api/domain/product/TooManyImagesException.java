package com.festdescans.api.domain.product;

import com.festdescans.api.domain.shared.DomainException;

public final class TooManyImagesException extends DomainException {

    public TooManyImagesException(String productId, int max) {
        super("Product " + productId + " already has " + max + " images");
    }
}
