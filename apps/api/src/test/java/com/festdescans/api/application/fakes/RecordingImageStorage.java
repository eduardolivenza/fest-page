package com.festdescans.api.application.fakes;

import com.festdescans.api.application.port.out.ImageStorage;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Keeps stored pictures in memory under https://media.test/; can be told to fail like a full disk. */
public final class RecordingImageStorage implements ImageStorage {

    public static final String BASE_URL = "https://media.test/";

    public record Stored(byte[] content, String mediaType) {
    }

    private final Map<String, Stored> stored = new LinkedHashMap<>();
    private final List<String> deleted = new ArrayList<>();
    private RuntimeException failure;

    @Override
    public synchronized String store(String key, byte[] content, String mediaType) {
        if (failure != null) {
            throw failure;
        }
        stored.put(key, new Stored(content, mediaType));
        return BASE_URL + key;
    }

    @Override
    public synchronized void delete(String url) {
        deleted.add(url);
        if (url.startsWith(BASE_URL)) {
            stored.remove(url.substring(BASE_URL.length()));
        }
    }

    public synchronized void failWith(RuntimeException e) {
        this.failure = e;
    }

    public synchronized Map<String, Stored> stored() {
        return Map.copyOf(stored);
    }

    public synchronized List<String> deleted() {
        return List.copyOf(deleted);
    }

    public synchronized void reset() {
        stored.clear();
        deleted.clear();
        failure = null;
    }
}
