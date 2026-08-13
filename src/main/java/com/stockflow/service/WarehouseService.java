package com.stockflow.service;

import com.stockflow.dto.request.*;
import com.stockflow.dto.response.*;
import com.stockflow.entity.Warehouse;
import com.stockflow.exception.ConflictException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.exception.ResourceNotFoundException;
import com.stockflow.repository.WarehouseRepository;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Owns warehouse lifecycle and lookup operations.
 */
@Service
public class WarehouseService {
    private final WarehouseRepository warehouses;

    public WarehouseService(WarehouseRepository warehouses) {
        this.warehouses = warehouses;
    }

    /**
     * Returns active warehouse lookup values.
     *
     * @return result produced by the operation
     */
    @Transactional(readOnly = true)
    public List<LookupResponse> warehouses() {
        return warehouses.findAllByActiveTrueOrderByNameAsc().stream()
                .map(
                        warehouse ->
                                new LookupResponse(
                                        warehouse.getId(),
                                        warehouse.getCode(),
                                        warehouse.getName(),
                                        warehouse.getLocation()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<WarehouseResponse> managedWarehouses() {
        return warehouses.findAllByOrderByNameAsc().stream().map(WarehouseResponse::from).toList();
    }

    /**
     * Creates a warehouse after enforcing code uniqueness.
     *
     * @param request validated request payload
     * @return result produced by the operation
     */
    @Transactional
    public LookupResponse create(WarehouseRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (warehouses.existsByCodeIgnoreCase(code)) {
            throw new ConflictException(
                    ErrorCode.WAREHOUSE_ALREADY_EXISTS, "Warehouse code already exists");
        }
        Warehouse warehouse =
                warehouses.save(new Warehouse(code, request.name().trim(), request.location()));
        return new LookupResponse(
                warehouse.getId(), warehouse.getCode(), warehouse.getName(), warehouse.getLocation());
    }

    @Transactional
    public WarehouseResponse update(Long id, WarehouseUpdateRequest request) {
        Warehouse warehouse = warehouses.findById(id).orElseThrow(() -> new ResourceNotFoundException(ErrorCode.WAREHOUSE_NOT_FOUND, "Warehouse not found"));
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (!warehouse.getCode().equalsIgnoreCase(code) && warehouses.existsByCodeIgnoreCase(code))
            throw new ConflictException(ErrorCode.WAREHOUSE_ALREADY_EXISTS, "Warehouse code already exists");
        warehouse.update(code, request.name().trim(), clean(request.location()), request.active());
        return WarehouseResponse.from(warehouse);
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
