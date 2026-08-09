package com.stockflow.domain.enums;

/** Defines the supported lifecycle states for purchase order. */
public enum PurchaseOrderStatus {
  DRAFT,
  SUBMITTED,
  APPROVED,
  PARTIALLY_RECEIVED,
  RECEIVED,
  CANCELLED
}
