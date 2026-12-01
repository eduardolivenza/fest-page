package com.festdescans.api.application.port.in;

import com.festdescans.api.domain.product.NewProductImage;
import com.festdescans.api.domain.product.Product;
import com.festdescans.api.domain.product.ProductChanges;
import com.festdescans.api.domain.product.ProductDraft;
import com.festdescans.api.domain.shared.Page;
import com.festdescans.api.domain.shared.PageRequest;
import java.util.List;
import java.util.Optional;

/** Back-office product management. */
public interface ManageProductsUseCase {

    /** Newest first. */
    Page<Product> listAllProducts(PageRequest page);

    Optional<Product> getProduct(String id);

    /** @throws com.festdescans.api.domain.product.SlugAlreadyUsedException if the slug is taken */
    Product createProduct(ProductDraft draft);

    /**
     * @throws com.festdescans.api.domain.shared.NotFoundException if there is no such product
     * @throws com.festdescans.api.domain.product.SlugAlreadyUsedException if the new slug is taken
     */
    Product updateProduct(String id, ProductChanges changes);

    /**
     * @throws com.festdescans.api.domain.shared.NotFoundException if there is no such product
     * @throws com.festdescans.api.domain.product.ProductInUseException if orders refer to it
     */
    void deleteProduct(String id);

    /**
     * Uploads a picture to the image storage and appends it to the product's images.
     *
     * @throws com.festdescans.api.domain.shared.NotFoundException if there is no such product
     * @throws com.festdescans.api.domain.product.UnsupportedImageException if it is not a JPEG, PNG or WebP
     * @throws com.festdescans.api.domain.product.TooManyImagesException if the product is full
     * @throws com.festdescans.api.application.port.out.ImageStorageException if the storage failed
     */
    Product addImage(String productId, NewProductImage image);

    /**
     * Removes the image from the product, then deletes the file from the storage (best effort).
     *
     * @throws com.festdescans.api.domain.shared.NotFoundException if there is no such product or image
     */
    void removeImage(String productId, String imageId);

    /**
     * @param imageIds every image of the product, in the new order (the first is the main picture)
     * @throws com.festdescans.api.domain.shared.NotFoundException if there is no such product
     * @throws com.festdescans.api.domain.shared.InvalidDataException if the ids are not the product's images
     */
    Product reorderImages(String productId, List<String> imageIds);
}
