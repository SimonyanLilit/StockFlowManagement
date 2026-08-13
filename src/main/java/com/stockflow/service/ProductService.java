package com.stockflow.service;

import com.stockflow.dto.request.ProductRequest;
import com.stockflow.dto.response.ProductResponse;
import com.stockflow.entity.Category;
import com.stockflow.entity.Product;
import com.stockflow.exception.ConflictException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CategoryRepository;
import com.stockflow.repository.ProductRepository;
import com.stockflow.repository.StockLevelRepository;

import java.math.BigDecimal;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns product catalog lifecycle and product queries.
 */
@Service
public class ProductService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final StockLevelRepository levels;

    public ProductService(
            ProductRepository products, CategoryRepository categories, StockLevelRepository levels) {
        this.products = products;
        this.categories = categories;
        this.levels = levels;
    }

    /**
     * Returns a filtered, paginated product list.
     *
     * @param query optional text used to filter the results
     * @param page  zero-based page index
     * @param size  maximum number of records requested per page
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public Page<ProductResponse> products(String query, int page, int size) {
        Pageable pageable =
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by("name"));
        Page<Product> result =
                query == null || query.isBlank()
                        ? products.findAll(pageable)
                        : products.search(query.trim(), pageable);
        return result.map(
                product -> ProductResponse.from(product, levels.totalForProduct(product.getId())));
    }

    /**
     * Creates a product after enforcing SKU uniqueness.
     *
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public ProductResponse create(ProductRequest request) {
        String sku = normalizedSku(request.sku());
        if (products.existsBySkuIgnoreCase(sku)) {
            throw new ConflictException(ErrorCode.SKU_ALREADY_EXISTS, "SKU already exists");
        }
        Product product =
                products.save(
                        new Product(
                                sku,
                                request.name().trim(),
                                request.description(),
                                category(request.categoryId()),
                                request.unit().trim().toUpperCase(Locale.ROOT),
                                request.unitPrice(),
                                request.reorderLevel()));
        return ProductResponse.from(product, BigDecimal.ZERO);
    }

    /**
     * Updates a product after enforcing SKU uniqueness.
     *
     * @param id      identifier of the requested record
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = require(id);
        String sku = normalizedSku(request.sku());
        if (products.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new ConflictException(ErrorCode.SKU_ALREADY_EXISTS, "SKU already exists");
        }
        product.update(
                sku,
                request.name().trim(),
                request.description(),
                category(request.categoryId()),
                request.unit().trim().toUpperCase(Locale.ROOT),
                request.unitPrice(),
                request.reorderLevel(),
                request.active() == null || request.active());
        return ProductResponse.from(product, levels.totalForProduct(id));
    }

    private Product require(Long id) {
        return products
                .findById(id)
                .orElseThrow(
                        () -> new ResourceNotFoundException(ErrorCode.PRODUCT_NOT_FOUND, "Product not found"));
    }

    private Category category(Long id) {
        return id == null
                ? null
                : categories
                .findById(id)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(
                                        ErrorCode.CATEGORY_NOT_FOUND, "Category not found"));
    }

    private String normalizedSku(String sku) {
        return sku.trim().toUpperCase(Locale.ROOT);
    }
}
