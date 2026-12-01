package com.festdescans.api.domain.product;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.festdescans.api.domain.shared.InvalidDataException;
import com.festdescans.api.domain.shared.NotFoundException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class ProductTest {

    private static final Instant T0 = Instant.parse("2026-11-01T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-11-02T10:00:00Z");

    private final AtomicInteger seq = new AtomicInteger();
    private final Supplier<String> ids = () -> "s" + seq.incrementAndGet();

    private ProductDraft draft(String slug, String price, List<NewProductSize> sizes) {
        return new ProductDraft("Matalàs", slug, null, new BigDecimal(price), ProductCategory.MATTRESS, false, sizes);
    }

    @Test
    void createsAProductWithSortedSizesAndTwoDecimalPrices() {
        Product p = Product.create(draft("matalas", "499.9",
                List.of(new NewProductSize(150, 190, new BigDecimal("599")),
                        new NewProductSize(90, 200, new BigDecimal("499.90")),
                        new NewProductSize(90, 190, new BigDecimal("489.90")))),
                "p1", ids, T0);

        assertThat(p.price()).isEqualByComparingTo("499.90").hasScaleOf(2);
        assertThat(p.sizes()).extracting(ProductSize::width, ProductSize::length)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(90, 190), org.assertj.core.groups.Tuple.tuple(90, 200),
                        org.assertj.core.groups.Tuple.tuple(150, 190));
        assertThat(p.sizes()).allSatisfy(s -> assertThat(s.productId()).isEqualTo("p1"));
        assertThat(p.createdAt()).isEqualTo(T0).isEqualTo(p.updatedAt());
    }

    @Test
    void rejectsInvalidSlugsAndPrices() {
        assertThatThrownBy(() -> Product.create(draft("Not A Slug", "10", null), "p1", ids, T0))
                .isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> Product.create(draft("ok", "0", null), "p1", ids, T0))
                .isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> new NewProductSize(0, 190, BigDecimal.TEN)).isInstanceOf(InvalidDataException.class);
    }

    @Test
    void updateChangesOnlyTheGivenFields() {
        Product p = Product.create(draft("matalas", "100", List.of(new NewProductSize(90, 190, BigDecimal.TEN))),
                "p1", ids, T0);

        Product updated = p.update(new ProductChanges(null, null, null, new BigDecimal("120"), null, true, null), ids, T1);

        assertThat(updated.name()).isEqualTo("Matalàs");
        assertThat(updated.price()).isEqualByComparingTo("120");
        assertThat(updated.featured()).isTrue();
        assertThat(updated.sizes()).isEqualTo(p.sizes());
        assertThat(updated.createdAt()).isEqualTo(T0);
        assertThat(updated.updatedAt()).isEqualTo(T1);
    }

    @Test
    void updateWithSizesReplacesThemAndAnEmptyListRemovesThem() {
        Product p = Product.create(draft("matalas", "100", List.of(new NewProductSize(90, 190, BigDecimal.TEN))),
                "p1", ids, T0);

        Product replaced = p.update(new ProductChanges(null, null, null, null, null, null,
                List.of(new NewProductSize(135, 190, BigDecimal.ONE))), ids, T1);
        Product cleared = p.update(new ProductChanges(null, null, null, null, null, null, List.of()), ids, T1);

        assertThat(replaced.sizes()).singleElement().satisfies(s -> {
            assertThat(s.width()).isEqualTo(135);
            assertThat(s.id()).isNotEqualTo(p.sizes().getFirst().id());
        });
        assertThat(cleared.sizes()).isEmpty();
    }

    @Test
    void loadingAnExistingRowNeverValidates() {
        // Rows already in the database are accepted as they are (e.g. a legacy price of 0).
        Product legacy = new Product("p1", "X", "Legacy Slug", null, BigDecimal.ZERO, ProductCategory.BED, false,
                null, null, T0, T0);
        assertThat(legacy.images()).isEmpty();
        assertThat(legacy.sizes()).isEmpty();
    }

    @Test
    void keepsOnlyTheFirstImageByPosition() {
        Product p = new Product("p1", "X", "x", null, BigDecimal.ONE, ProductCategory.BED, false,
                List.of(new ProductImage("b", "/b", null, 2, "p1"), new ProductImage("a", "/a", null, 1, "p1")),
                List.of(), T0, T0);

        assertThat(p.withFirstImageOnly().images()).extracting(ProductImage::id).containsExactly("a");
    }

    private Product withImages(String... imageIds) {
        Product p = Product.create(draft("matalas", "100", null), "p1", ids, T0);
        for (String imageId : imageIds) {
            p = p.withImageAdded(imageId, "https://media.test/" + imageId + ".jpg", null, T0);
        }
        return p;
    }

    @Test
    void appendsImagesAfterTheLastOne() {
        Product p = withImages("a").withImageAdded("b", "https://media.test/b.jpg", "  Vista lateral ", T1);

        assertThat(p.images()).extracting(ProductImage::id).containsExactly("a", "b");
        assertThat(p.images()).extracting(ProductImage::position).containsExactly(0, 1);
        assertThat(p.images().get(1).alt()).isEqualTo("Vista lateral");
        assertThat(p.images().get(1).productId()).isEqualTo("p1");
        assertThat(p.updatedAt()).isEqualTo(T1);
        assertThat(withImages().withImageAdded("x", "u", " ", T1).images().getFirst().alt()).isNull();
    }

    @Test
    void limitsTheNumberOfImagesAndTheAltLength() {
        Product full = withImages("1", "2", "3", "4", "5", "6", "7", "8", "9", "10");

        assertThatThrownBy(full::requireRoomForImage).isInstanceOf(TooManyImagesException.class);
        assertThatThrownBy(() -> full.withImageAdded("11", "u", null, T1)).isInstanceOf(TooManyImagesException.class);
        assertThatThrownBy(() -> withImages().withImageAdded("x", "u", "a".repeat(201), T1))
                .isInstanceOf(InvalidDataException.class);
    }

    @Test
    void removesAnImage() {
        Product p = withImages("a", "b", "c").withImageRemoved("b", T1);

        assertThat(p.images()).extracting(ProductImage::id).containsExactly("a", "c");
        assertThat(p.updatedAt()).isEqualTo(T1);
        assertThatThrownBy(() -> p.withImageRemoved("b", T1)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void reordersImagesWhenGivenEveryIdOnce() {
        Product p = withImages("a", "b", "c").withImagesOrdered(List.of("c", "a", "b"), T1);

        assertThat(p.images()).extracting(ProductImage::id).containsExactly("c", "a", "b");
        assertThat(p.images()).extracting(ProductImage::position).containsExactly(0, 1, 2);
        assertThatThrownBy(() -> p.withImagesOrdered(List.of("a", "b"), T1)).isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> p.withImagesOrdered(List.of("a", "a", "b"), T1))
                .isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> p.withImagesOrdered(List.of("a", "b", "x"), T1))
                .isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> p.withImagesOrdered(null, T1)).isInstanceOf(InvalidDataException.class);
    }

    private ProductDraft draftWith(Map<String, ProductTranslation> translations) {
        return new ProductDraft("Colchón", "colchon", "Firme", new BigDecimal("100"), ProductCategory.MATTRESS, false,
                null, translations);
    }

    @Test
    void createsAProductWithItsCatalanTranslation() {
        Product p = Product.create(draftWith(Map.of("ca", new ProductTranslation(" Matalàs ", "Ferm"))), "p1", ids, T0);

        assertThat(p.name()).isEqualTo("Colchón");
        assertThat(p.translations()).containsExactly(Map.entry("ca", new ProductTranslation("Matalàs", "Ferm")));
        assertThat(Product.create(draftWith(null), "p2", ids, T0).translations()).isEmpty();
    }

    @Test
    void dropsBlankTranslationsAndKeepsPartialOnes() {
        assertThat(Product.create(draftWith(Map.of("ca", new ProductTranslation(" ", ""))), "p1", ids, T0)
                .translations()).isEmpty();
        assertThat(Product.create(draftWith(Map.of("ca", new ProductTranslation(null, "Només descripció"))), "p1",
                ids, T0).translations().get("ca")).isEqualTo(new ProductTranslation(null, "Només descripció"));
    }

    @Test
    void rejectsUnsupportedLanguagesAndInvalidNames() {
        assertThatThrownBy(() -> Product.create(draftWith(Map.of("en", new ProductTranslation("Mattress", null))),
                "p1", ids, T0)).isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> Product.create(draftWith(Map.of("es", new ProductTranslation("Colchón", null))),
                "p1", ids, T0)).as("Spanish is the base text, not a translation")
                .isInstanceOf(InvalidDataException.class);
        assertThatThrownBy(() -> Product.create(draftWith(Map.of("ca", new ProductTranslation("M", null))), "p1",
                ids, T0)).isInstanceOf(InvalidDataException.class);
    }

    @Test
    void updateReplacesTranslationsOnlyWhenGiven() {
        Product p = Product.create(draftWith(Map.of("ca", new ProductTranslation("Matalàs", "Ferm"))), "p1", ids, T0);

        assertThat(p.update(new ProductChanges("Colchón nuevo", null, null, null, null, null, null), ids, T1)
                .translations()).containsKey("ca");
        assertThat(p.update(new ProductChanges(null, null, null, null, null, null, null, Map.of()), ids, T1)
                .translations()).isEmpty();
        assertThat(p.update(new ProductChanges(null, null, null, null, null, null, null,
                Map.of("ca", new ProductTranslation("Matalàs nou", null))), ids, T1).translations().get("ca"))
                .isEqualTo(new ProductTranslation("Matalàs nou", null));
    }

    @Test
    void imageChangesKeepTheTranslations() {
        Product p = Product.create(draftWith(Map.of("ca", new ProductTranslation("Matalàs", null))), "p1", ids, T0)
                .withImageAdded("i1", "u1", null, T1)
                .withImageAdded("i2", "u2", null, T1);

        assertThat(p.translations()).containsKey("ca");
        assertThat(p.withImagesOrdered(List.of("i2", "i1"), T1).translations()).containsKey("ca");
        assertThat(p.withImageRemoved("i1", T1).translations()).containsKey("ca");
        assertThat(p.withFirstImageOnly().translations()).containsKey("ca");
    }
}
