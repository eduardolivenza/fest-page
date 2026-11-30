package com.festdescans.api.domain.product;

import com.festdescans.api.domain.shared.DomainException;

/** The uploaded file is not a JPEG, PNG or WebP picture. */
public final class UnsupportedImageException extends DomainException {

    public UnsupportedImageException() {
        super("Unsupported image format");
    }
}
