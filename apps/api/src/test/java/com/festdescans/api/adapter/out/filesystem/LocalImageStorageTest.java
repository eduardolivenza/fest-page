package com.festdescans.api.adapter.out.filesystem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.festdescans.api.application.port.out.ImageStorageException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalImageStorageTest {

    @TempDir
    Path tmp;

    @Test
    void storesTheFileUnderItsKeyAndReturnsItsPublicUrl() throws Exception {
        LocalImageStorage storage = new LocalImageStorage(tmp.resolve("media"), "https://api.test/media/");

        String url = storage.store("products/p1/i1.jpg", new byte[] {1, 2, 3}, "image/jpeg");

        assertThat(url).isEqualTo("https://api.test/media/products/p1/i1.jpg");
        assertThat(Files.readAllBytes(tmp.resolve("media/products/p1/i1.jpg"))).containsExactly(1, 2, 3);
        try (var files = Files.list(tmp.resolve("media/products/p1"))) {
            assertThat(files).as("no temporary files left behind").hasSize(1);
        }
    }

    @Test
    void deletesItsOwnFilesAndTheEmptyProductFolder() throws Exception {
        LocalImageStorage storage = new LocalImageStorage(tmp, "https://api.test/media");
        String first = storage.store("products/p1/i1.jpg", new byte[] {1}, "image/jpeg");
        String second = storage.store("products/p1/i2.png", new byte[] {2}, "image/png");

        storage.delete(first);
        assertThat(tmp.resolve("products/p1/i1.jpg")).doesNotExist();
        assertThat(tmp.resolve("products/p1/i2.png")).exists();

        storage.delete(second);
        assertThat(tmp.resolve("products/p1")).doesNotExist();
        assertThat(tmp.resolve("products")).exists();

        storage.delete(first);
    }

    @Test
    void ignoresUrlsItDidNotCreate() throws Exception {
        Path outside = Files.writeString(tmp.resolve("secret.txt"), "keep");
        LocalImageStorage storage = new LocalImageStorage(tmp.resolve("media"), "https://api.test/media");

        storage.delete("https://elsewhere.test/products/p1/i1.jpg");
        storage.delete("https://api.test/media/../secret.txt");
        storage.delete("https://api.test/media/");
        storage.delete(null);

        assertThat(outside).exists();
    }

    @Test
    void refusesKeysOutsideTheDirectory() {
        LocalImageStorage storage = new LocalImageStorage(tmp.resolve("media"), "https://api.test/media");

        assertThatThrownBy(() -> storage.store("../escape.jpg", new byte[] {1}, "image/jpeg"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(tmp.resolve("escape.jpg")).doesNotExist();
    }

    @Test
    void reportsWriteFailuresAsStorageErrors() throws Exception {
        LocalImageStorage storage = new LocalImageStorage(tmp, "https://api.test/media");
        Files.writeString(tmp.resolve("products"), "a file where a folder should be");

        assertThatThrownBy(() -> storage.store("products/p1/i1.jpg", new byte[] {1}, "image/jpeg"))
                .isInstanceOf(ImageStorageException.class);
    }
}
