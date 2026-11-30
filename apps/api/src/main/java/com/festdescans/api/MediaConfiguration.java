package com.festdescans.api;

import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Serves the uploaded product pictures read-only at {@code /media/**} from {@code MEDIA_DIR}. Every upload gets a
 * new file name, so files are immutable: browsers and Cloudflare cache them for a year and most requests never
 * reach the server. Missing files are a JSON 404 like any unknown route.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(MediaProperties.class)
class MediaConfiguration implements WebMvcConfigurer {

    private final MediaProperties media;

    MediaConfiguration(MediaProperties media) {
        this.media = media;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        if (!media.enabled()) {
            return;
        }
        String location = media.dir().toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler(MediaProperties.URL_PATH + "/**")
                .addResourceLocations(location.endsWith("/") ? location : location + "/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable());
    }
}
