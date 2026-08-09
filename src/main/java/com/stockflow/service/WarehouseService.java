package com.stockflow.service;

import com.stockflow.dto.request.WarehouseRequest;
import com.stockflow.dto.response.LookupResponse;
import com.stockflow.entity.Warehouse;
import com.stockflow.exception.ConflictException;
import com.stockflow.exception.ErrorCode;
import com.stockflow.repository.WarehouseRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Owns warehouse lifecycle and lookup operations. */
@Service
public class WarehouseService {
  private final WarehouseRepository warehouses;

  public WarehouseService(WarehouseRepository warehouses) {
    this.warehouses = warehouses;
  }

  /** Returns active warehouse lookup values. */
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

  /** Creates a warehouse after enforcing code uniqueness. */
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
}
