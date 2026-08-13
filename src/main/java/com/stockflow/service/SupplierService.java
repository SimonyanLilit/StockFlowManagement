package com.stockflow.service;

import com.stockflow.dto.request.SupplierRequest;
import com.stockflow.dto.response.SupplierResponse;
import com.stockflow.entity.Supplier;
import com.stockflow.exception.ConflictException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.SupplierRepository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns supplier lifecycle and supplier lookup operations.
 */
@Service
public class SupplierService {
    private final SupplierRepository suppliers;

    public SupplierService(SupplierRepository suppliers) {
        this.suppliers = suppliers;
    }

    /**
     * Returns a filtered, paginated supplier list.
     *
     * @param query optional text used to filter the results
     * @param page  zero-based page index
     * @param size  maximum number of records requested per page
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public Page<SupplierResponse> suppliers(String query, int page, int size) {
        return suppliers
                .search(
                        query == null ? "" : query.trim(),
                        PageRequest.of(
                                Math.max(0, page), Math.min(Math.max(size, 1), 100), Sort.by("companyName")))
                .map(SupplierResponse::from);
    }

    /**
     * Returns active suppliers for order entry.
     *
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public List<SupplierResponse> activeSuppliers() {
        return suppliers.findByActiveTrueOrderByCompanyNameAsc().stream()
                .map(SupplierResponse::from)
                .toList();
    }

    /**
     * Creates a supplier after enforcing company-name uniqueness.
     *
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        String name = request.companyName().trim();
        if (suppliers.existsByCompanyNameIgnoreCase(name)) {
            throw new ConflictException(ErrorCode.SUPPLIER_ALREADY_EXISTS, "Supplier already exists");
        }
        Supplier supplier =
                new Supplier(
                        name,
                        clean(request.contactName()),
                        clean(request.email()),
                        clean(request.phone()),
                        clean(request.address()));
        return SupplierResponse.from(suppliers.save(supplier));
    }

    /**
     * Updates a supplier after enforcing company-name uniqueness.
     *
     * @param id      identifier of the requested record
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public SupplierResponse update(Long id, SupplierRequest request) {
        Supplier supplier = require(id);
        String name = request.companyName().trim();
        if (suppliers.existsByCompanyNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException(ErrorCode.SUPPLIER_ALREADY_EXISTS, "Supplier already exists");
        }
        supplier.update(
                name,
                clean(request.contactName()),
                clean(request.email()),
                clean(request.phone()),
                clean(request.address()),
                request.active() == null || request.active());
        return SupplierResponse.from(supplier);
    }

    private Supplier require(Long id) {
        return suppliers
                .findById(id)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(ErrorCode.SUPPLIER_NOT_FOUND, "Supplier not found"));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
