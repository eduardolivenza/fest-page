package com.festdescans.api.adapter.in.web.product;

import com.festdescans.api.application.port.in.ManageProductsUseCase;
import com.festdescans.api.domain.product.NewProductImage;
import com.festdescans.api.domain.shared.InvalidDataException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Product pictures: stored by the image storage (MEDIA_DIR), referenced by URL in the product. */
@RestController
@RequestMapping("/api/admin/products/{id}/images")
class AdminProductImageController {

    private final ManageProductsUseCase products;

    AdminProductImageController(ManageProductsUseCase products) {
        this.products = products;
    }

    /** Multipart form: {@code file} (JPEG, PNG or WebP, max 10 MB) and optional {@code alt}. Returns the product. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    ProductResponse upload(@PathVariable String id, @RequestPart("file") MultipartFile file,
            @RequestParam(required = false) String alt) {
        if (file.isEmpty()) {
            throw new InvalidDataException("file is empty");
        }
        try {
            return ProductResponse.from(products.addImage(id, new NewProductImage(file.getBytes(), alt)));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @DeleteMapping("/{imageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String id, @PathVariable String imageId) {
        products.removeImage(id, imageId);
    }

    /** Body {@code { "imageIds": [...] }}: every image of the product, the main picture first. */
    @PutMapping("/order")
    ProductResponse reorder(@PathVariable String id, @RequestBody @Valid ReorderImagesRequest body) {
        return ProductResponse.from(products.reorderImages(id, body.imageIds()));
    }

    record ReorderImagesRequest(@NotNull @Size(max = 50) List<@NotNull String> imageIds) {
    }
}
