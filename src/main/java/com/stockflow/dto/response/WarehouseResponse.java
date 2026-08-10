package com.stockflow.dto.response;

import com.stockflow.entity.Warehouse;

public record WarehouseResponse(Long id, String code, String name, String location, boolean active) {
  public static WarehouseResponse from(Warehouse warehouse) {
    return new WarehouseResponse(warehouse.getId(), warehouse.getCode(), warehouse.getName(), warehouse.getLocation(), warehouse.isActive());
  }
}
