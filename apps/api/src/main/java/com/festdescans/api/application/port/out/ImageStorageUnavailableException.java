package com.festdescans.api.application.port.out;

/** No image storage is configured (MEDIA_DIR not set, e.g. local dev). */
public final class ImageStorageUnavailableException extends ImageStorageException {

    public ImageStorageUnavailableException() {
        super("Image storage is not configured");
    }
}
