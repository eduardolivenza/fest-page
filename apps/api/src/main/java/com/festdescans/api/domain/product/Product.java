package com.festdescans.api.domain.product;

import com.festdescans.api.domain.shared.InvalidDataException;
import com.festdescans.api.domain.shared.Money;
import com.festdescans.api.domain.shared.NotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.regex.Pattern;

/**
 * A catalogue product. Images come ordered by position and sizes by width then length.
 * {@code name} and {@code description} are the base text, in Spanish ({@link #BASE_LOCALE}: the language the
 * catalogue was written in); {@code translations} holds the other languages by locale (Catalan for now), and the
 * site falls back to the base text where a translation is missing.
 * The canonical constructor only normalises: it accepts any row already in the database.
 * Business rules apply when a product is created or changed.
 */
public record Product(
        String id,
        String name,
        String slug,
        String description,
        BigDecimal price,
        ProductCategory category,
        boolean featured,
        List<ProductImage> images,
        List<ProductSize> sizes,
        Instant createdAt,
        Instant updatedAt,
        Map<String, ProductTranslation> translations) {

    /** Language of {@code name} and {@code description}. */
    public static final String BASE_LOCALE = "es";
    /** Languages a product can be translated to (the public site's other languages). */
    public static final Set<String> TRANSLATION_LOCALES = Set.of("ca");

    /** Pictures per product (the back office uploads them one by one). */
    public static final int MAX_IMAGES = 10;
    public static final int MAX_ALT_LENGTH = 200;

    private static final Pattern SLUG = Pattern.compile("^[a-z0-9-]+$");

    public Product {
        Objects.requireNonNull(id, "id");
        images = images == null ? List.of()
                : images.stream().sorted(Comparator.comparingInt(ProductImage::position)).toList();
        sizes = sizes == null ? List.of()
                : sizes.stream()
                        .sorted(Comparator.comparingInt(ProductSize::width).thenComparingInt(ProductSize::length))
                        .toList();
        translations = translations == null ? Map.of() : Map.copyOf(translations);
    }

    /** Without translations. */
    public Product(String id, String name, String slug, String description, BigDecimal price,
            ProductCategory category, boolean featured, List<ProductImage> images, List<ProductSize> sizes,
            Instant createdAt, Instant updatedAt) {
        this(id, name, slug, description, price, category, featured, images, sizes, createdAt, updatedAt, Map.of());
    }

    public static Product create(ProductDraft draft, String id, Supplier<String> ids, Instant now) {
        List<ProductSize> sizes = toSizes(draft.sizes(), id, ids);
        return new Product(id, requireName(draft.name()), requireSlug(draft.slug()), draft.description(),
                Money.requirePositivePrice(draft.price()), Objects.requireNonNull(draft.category(), "category"),
                draft.featured(), List.of(), sizes, now, now, toTranslations(draft.translations()));
    }

    public Product update(ProductChanges changes, Supplier<String> ids, Instant now) {
        return new Product(
                id,
                changes.name() != null ? requireName(changes.name()) : name,
                changes.slug() != null ? requireSlug(changes.slug()) : slug,
                changes.description() != null ? changes.description() : description,
                changes.price() != null ? Money.requirePositivePrice(changes.price()) : price,
                changes.category() != null ? changes.category() : category,
                changes.featured() != null ? changes.featured() : featured,
                images,
                changes.sizes() != null ? toSizes(changes.sizes(), id, ids) : sizes,
                createdAt,
                now,
                changes.translations() != null ? toTranslations(changes.translations()) : translations);
    }

    /** @throws TooManyImagesException if the product already has {@link #MAX_IMAGES} images */
    public void requireRoomForImage() {
        if (images.size() >= MAX_IMAGES) {
            throw new TooManyImagesException(id, MAX_IMAGES);
        }
    }

    /** Appends an image after the current last one. */
    public Product withImageAdded(String imageId, String url, String alt, Instant now) {
        requireRoomForImage();
        int position = images.isEmpty() ? 0 : images.getLast().position() + 1;
        List<ProductImage> updated = new ArrayList<>(images);
        updated.add(new ProductImage(imageId, url, normaliseAlt(alt), position, id));
        return withImages(updated, now);
    }

    /** @throws NotFoundException if the product has no such image */
    public Product withImageRemoved(String imageId, Instant now) {
        image(imageId);
        return withImages(images.stream().filter(i -> !i.id().equals(imageId)).toList(), now);
    }

    /**
     * Puts the images in the given order (the first one is the main picture).
     *
     * @throws InvalidDataException unless {@code imageIds} lists every image of the product exactly once
     */
    public Product withImagesOrdered(List<String> imageIds, Instant now) {
        if (imageIds == null || imageIds.size() != images.size() || new HashSet<>(imageIds).size() != images.size()) {
            throw new InvalidDataException("imageIds must list every image of the product once");
        }
        List<ProductImage> ordered = new ArrayList<>();
        for (int position = 0; position < imageIds.size(); position++) {
            String imageId = imageIds.get(position);
            ProductImage image = images.stream().filter(i -> i.id().equals(imageId)).findFirst()
                    .orElseThrow(() -> new InvalidDataException("imageIds must list every image of the product once"));
            ordered.add(new ProductImage(image.id(), image.url(), image.alt(), position, id));
        }
        return withImages(ordered, now);
    }

    /** @throws NotFoundException if the product has no such image */
    public ProductImage image(String imageId) {
        return images.stream().filter(i -> i.id().equals(imageId)).findFirst()
                .orElseThrow(() -> new NotFoundException("Image", imageId));
    }

    private Product withImages(List<ProductImage> newImages, Instant now) {
        return new Product(id, name, slug, description, price, category, featured, newImages, sizes, createdAt, now,
                translations);
    }

    private static String normaliseAlt(String alt) {
        if (alt == null || alt.isBlank()) {
            return null;
        }
        String stripped = alt.strip();
        if (stripped.length() > MAX_ALT_LENGTH) {
            throw new InvalidDataException("alt must have at most " + MAX_ALT_LENGTH + " characters");
        }
        return stripped;
    }

    /** Same product with only its first image (the public listing shows one thumbnail). */
    public Product withFirstImageOnly() {
        return images.size() <= 1 ? this
                : new Product(id, name, slug, description, price, category, featured, images.subList(0, 1), sizes,
                        createdAt, updatedAt, translations);
    }

    /**
     * Keeps only the supported languages' non-blank texts; a translation with neither name nor description is
     * dropped.
     *
     * @throws InvalidDataException for an unsupported language or an invalid name
     */
    private static Map<String, ProductTranslation> toTranslations(Map<String, ProductTranslation> translations) {
        if (translations == null) {
            return Map.of();
        }
        Map<String, ProductTranslation> result = new TreeMap<>();
        translations.forEach((locale, translation) -> {
            if (!TRANSLATION_LOCALES.contains(locale)) {
                throw new InvalidDataException("unsupported translation language: " + locale);
            }
            if (translation == null) {
                return;
            }
            String name = blankToNull(translation.name());
            String description = blankToNull(translation.description());
            if (name != null || description != null) {
                result.put(locale, new ProductTranslation(name == null ? null : requireName(name), description));
            }
        });
        return result;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static List<ProductSize> toSizes(List<NewProductSize> sizes, String productId, Supplier<String> ids) {
        if (sizes == null) {
            return List.of();
        }
        return sizes.stream()
                .map(s -> new ProductSize(ids.get(), s.width(), s.length(), s.price(), productId))
                .toList();
    }

    private static String requireName(String name) {
        if (name == null || name.length() < 2 || name.length() > 200) {
            throw new InvalidDataException("name must have 2 to 200 characters");
        }
        return name;
    }

    private static String requireSlug(String slug) {
        if (slug == null || !SLUG.matcher(slug).matches()) {
            throw new InvalidDataException("slug may only contain a-z, 0-9 and -");
        }
        return slug;
    }
}
