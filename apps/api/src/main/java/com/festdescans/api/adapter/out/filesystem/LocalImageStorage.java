package com.festdescans.api.adapter.out.filesystem;

import com.festdescans.api.application.port.out.ImageStorage;
import com.festdescans.api.application.port.out.ImageStorageException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Product pictures as files under a directory (a PersistentVolume in the cluster), served by the api itself at
 * {@code publicUrl} (see {@code MediaConfiguration}). A key {@code products/p1/i1.jpg} is the file
 * {@code <dir>/products/p1/i1.jpg} and the URL {@code <publicUrl>/products/p1/i1.jpg}.
 *
 * <p>Writes go to a temporary file first and are moved into place, so a half-written picture is never served.
 */
public final class LocalImageStorage implements ImageStorage {

    private static final Logger log = LoggerFactory.getLogger(LocalImageStorage.class);

    private final Path dir;
    private final String publicUrl;

    /** Creates {@code dir} if needed: fails at startup, not at the first upload, when it is not writable. */
    public LocalImageStorage(Path dir, String publicUrl) {
        try {
            this.dir = Files.createDirectories(dir).toRealPath();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create the media directory " + dir, e);
        }
        if (!Files.isWritable(this.dir)) {
            throw new IllegalStateException("The media directory " + this.dir + " is not writable");
        }
        this.publicUrl = publicUrl.replaceAll("/+$", "");
    }

    @Override
    public String store(String key, byte[] content, String mediaType) {
        Path target = resolve(key);
        try {
            Files.createDirectories(target.getParent());
            Path temp = Files.createTempFile(target.getParent(), ".upload-", ".tmp");
            try {
                Files.write(temp, content);
                Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (IOException e) {
            throw new ImageStorageException("Could not write " + key + ": " + e, e);
        }
        log.info("Stored image {} ({} bytes)", key, content.length);
        return publicUrl + "/" + key;
    }

    @Override
    public void delete(String url) {
        String prefix = publicUrl + "/";
        if (url == null || !url.startsWith(prefix) || url.length() == prefix.length()) {
            return;
        }
        String key = url.substring(prefix.length());
        try {
            Path file = resolve(key);
            Files.deleteIfExists(file);
            // Drop the product's folder once its last picture is gone.
            Path parent = file.getParent();
            if (!parent.equals(dir) && isEmptyDirectory(parent)) {
                Files.deleteIfExists(parent);
            }
        } catch (IOException | RuntimeException e) {
            log.warn("Image {} not deleted: {}", key, e.toString());
        }
    }

    /** The key's file, refusing anything that would land outside {@code dir} ({@code ..}, absolute paths). */
    private Path resolve(String key) {
        Path file = dir.resolve(key).normalize();
        if (!file.startsWith(dir) || file.equals(dir)) {
            throw new IllegalArgumentException("Invalid image key " + key);
        }
        return file;
    }

    private static boolean isEmptyDirectory(Path path) throws IOException {
        if (!Files.isDirectory(path)) {
            return false;
        }
        try (var entries = Files.list(path)) {
            return entries.findAny().isEmpty();
        }
    }
}
