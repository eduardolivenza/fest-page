package com.festdescans.api;

import java.nio.file.Path;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Product pictures are files under {@code dir} (a PersistentVolume in the cluster), served by the api at
 * {@code /media/**}. Without a directory, uploads answer 503; pictures already in the database keep working.
 *
 * @param dir       env MEDIA_DIR, e.g. /data/media
 * @param publicUrl env MEDIA_PUBLIC_URL, the public URL of {@code /media}, e.g. https://api.festdescans.com/media
 */
@ConfigurationProperties("festpage.media")
record MediaProperties(Path dir, String publicUrl) {

    static final String URL_PATH = "/media";

    MediaProperties {
        publicUrl = publicUrl == null ? "" : publicUrl.strip().replaceAll("/+$", "");
    }

    boolean enabled() {
        return dir != null && !dir.toString().isBlank() && !publicUrl.isEmpty();
    }
}
