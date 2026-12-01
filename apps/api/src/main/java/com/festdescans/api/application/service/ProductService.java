package com.festdescans.api.application.service;

import com.festdescans.api.application.port.in.BrowseProductsUseCase;
import com.festdescans.api.application.port.in.ManageProductsUseCase;
import com.festdescans.api.application.port.out.IdGenerator;
import com.festdescans.api.application.port.out.ImageStorage;
import com.festdescans.api.application.port.out.ProductRepository;
import com.festdescans.api.application.port.out.TransactionRunner;
import com.festdescans.api.domain.product.ImageFormat;
import com.festdescans.api.domain.product.NewProductImage;
import com.festdescans.api.domain.product.Product;
import com.festdescans.api.domain.product.ProductImage;
import com.festdescans.api.domain.product.ProductChanges;
import com.festdescans.api.domain.product.ProductDraft;
import com.festdescans.api.domain.product.ProductFilter;
import com.festdescans.api.domain.product.SlugAlreadyUsedException;
import com.festdescans.api.domain.product.UnsupportedImageException;
import com.festdescans.api.domain.shared.NotFoundException;
import com.festdescans.api.domain.shared.Page;
import com.festdescans.api.domain.shared.PageRequest;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

public final class ProductService implements BrowseProductsUseCase, ManageProductsUseCase {

    private final ProductRepository products;
    private final IdGenerator ids;
    private final TransactionRunner tx;
    private final ImageStorage images;
    private final Clock clock;

    public ProductService(ProductRepository products, ImageStorage images, IdGenerator ids, TransactionRunner tx,
            Clock clock) {
        this.products = products;
        this.images = images;
        this.ids = ids;
        this.tx = tx;
        this.clock = clock;
    }

    @Override
    public Page<Product> listProducts(ProductFilter filter, PageRequest page) {
        // The public listing only needs a thumbnail.
        return products.findCatalogPage(filter, page).map(Product::withFirstImageOnly);
    }

    @Override
    public Optional<Product> findProduct(String idOrSlug) {
        return products.findByIdOrSlug(idOrSlug);
    }

    @Override
    public Page<Product> listAllProducts(PageRequest page) {
        return products.findPage(page);
    }

    @Override
    public Optional<Product> getProduct(String id) {
        return products.findById(id);
    }

    @Override
    public Product createProduct(ProductDraft draft) {
        return tx.inTransaction(() -> {
            requireFreeSlug(draft.slug(), null);
            Product product = Product.create(draft, ids.newId(), ids::newId, Timestamps.now(clock));
            return products.save(product);
        });
    }

    @Override
    public Product updateProduct(String id, ProductChanges changes) {
        return tx.inTransaction(() -> {
            Product current = products.findById(id).orElseThrow(() -> new NotFoundException("Product", id));
            if (changes.slug() != null) {
                requireFreeSlug(changes.slug(), id);
            }
            return products.save(current.update(changes, ids::newId, Timestamps.now(clock)));
        });
    }

    @Override
    public void deleteProduct(String id) {
        List<ProductImage> pictures = products.findById(id).map(Product::images).orElse(List.of());
        if (!products.deleteById(id)) {
            throw new NotFoundException("Product", id);
        }
        pictures.forEach(image -> images.delete(image.url()));
    }

    @Override
    public Product addImage(String productId, NewProductImage upload) {
        // Checked before uploading, so a rejected picture never reaches the storage.
        requireProduct(productId).requireRoomForImage();
        ImageFormat format = ImageFormat.detect(upload.content()).orElseThrow(UnsupportedImageException::new);
        String imageId = ids.newId();
        // Never inside a transaction: the upload can take seconds.
        String url = images.store("products/" + productId + "/" + imageId + "." + format.extension(),
                upload.content(), format.mediaType());
        try {
            return tx.inTransaction(() -> products.save(
                    requireProduct(productId).withImageAdded(imageId, url, upload.alt(), Timestamps.now(clock))));
        } catch (RuntimeException e) {
            images.delete(url);
            throw e;
        }
    }

    @Override
    public void removeImage(String productId, String imageId) {
        String url = tx.inTransaction(() -> {
            Product product = requireProduct(productId);
            String removed = product.image(imageId).url();
            products.save(product.withImageRemoved(imageId, Timestamps.now(clock)));
            return removed;
        });
        images.delete(url);
    }

    @Override
    public Product reorderImages(String productId, List<String> imageIds) {
        return tx.inTransaction(() -> products.save(
                requireProduct(productId).withImagesOrdered(imageIds, Timestamps.now(clock))));
    }

    private Product requireProduct(String id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Product", id));
    }

    private void requireFreeSlug(String slug, String ownerId) {
        products.findBySlug(slug)
                .filter(other -> !other.id().equals(ownerId))
                .ifPresent(other -> {
                    throw new SlugAlreadyUsedException(slug);
                });
    }
}
