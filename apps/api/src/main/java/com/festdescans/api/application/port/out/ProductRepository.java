package com.festdescans.api.application.port.out;

import com.festdescans.api.domain.product.Product;
import com.festdescans.api.domain.product.ProductFilter;
import com.festdescans.api.domain.shared.Page;
import com.festdescans.api.domain.shared.PageRequest;
import java.util.Optional;

public interface ProductRepository {

    /** Featured first, then newest first. */
    Page<Product> findCatalogPage(ProductFilter filter, PageRequest page);

    /** Newest first. */
    Page<Product> findPage(PageRequest page);

    Optional<Product> findById(String id);

    /** Matches either the id or the slug. */
    Optional<Product> findByIdOrSlug(String idOrSlug);

    Optional<Product> findBySlug(String slug);

    /** Inserts or updates the product and replaces its images and sizes with the given ones. */
    Product save(Product product);

    /** @return false if there was no such product */
    boolean deleteById(String id);
}
