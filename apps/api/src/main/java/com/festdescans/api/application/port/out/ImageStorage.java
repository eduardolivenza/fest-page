package com.festdescans.api.application.port.out;

/** Publicly readable storage for product pictures (files on a PersistentVolume in production). */
public interface ImageStorage {

    /**
     * Stores the object, publicly readable, and returns its public URL.
     *
     * @throws ImageStorageUnavailableException if no storage is configured
     * @throws ImageStorageException if the storage did not accept it
     */
    String store(String key, byte[] content, String mediaType);

    /**
     * Best effort, never throws: deletes an object this storage returned the URL of. URLs it did not create
     * (e.g. pictures hosted elsewhere and inserted by hand) are ignored.
     */
    void delete(String url);
}
