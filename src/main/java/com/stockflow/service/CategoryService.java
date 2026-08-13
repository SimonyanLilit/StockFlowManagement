package com.stockflow.service;

import com.stockflow.dto.request.CategoryRequest;
import com.stockflow.dto.response.LookupResponse;
import com.stockflow.entity.Category;
import com.stockflow.exception.ConflictException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.CategoryRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns product-category lifecycle and lookup operations.
 */
@Service
public class CategoryService {
    private final CategoryRepository categories;

    public CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    /**
     * Returns the available product categories.
     *
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public List<LookupResponse> categories() {
        return categories.findAllByOrderByNameAsc().stream()
                .map(
                        category ->
                                new LookupResponse(
                                        category.getId(), null, category.getName(), category.getDescription()))
                .toList();
    }

    /**
     * Creates a category after enforcing name uniqueness.
     *
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public LookupResponse create(CategoryRequest request) {
        String name = request.name().trim();
        if (categories.existsByNameIgnoreCase(name)) {
            throw new ConflictException(ErrorCode.CATEGORY_ALREADY_EXISTS, "Category already exists");
        }
        Category category = categories.save(new Category(name, request.description()));
        return new LookupResponse(
                category.getId(), null, category.getName(), category.getDescription());
    }

    @Transactional
    public LookupResponse update(Long id, CategoryRequest request) {
        Category category = categories.findById(id).orElseThrow(() -> new ResourceNotFoundException(ErrorCode.CATEGORY_NOT_FOUND, "Category not found"));
        String name = request.name().trim();
        if (!category.getName().equalsIgnoreCase(name) && categories.existsByNameIgnoreCase(name))
            throw new ConflictException(ErrorCode.CATEGORY_ALREADY_EXISTS, "Category already exists");
        category.update(name, request.description() == null || request.description().isBlank() ? null : request.description().trim());
        return new LookupResponse(category.getId(), null, category.getName(), category.getDescription());
    }
}
