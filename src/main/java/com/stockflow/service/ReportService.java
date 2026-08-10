package com.stockflow.service;

import com.stockflow.dto.response.*;
import com.stockflow.exception.BusinessRuleException;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Produces read-only operational reports from authoritative transactional data. */
@Service
public class ReportService {
  private final EntityManager entityManager;
  public ReportService(EntityManager entityManager) { this.entityManager = entityManager; }

  @Transactional(readOnly = true)
  public OperationalDashboardResponse dashboard() {
    Object[] row = (Object[]) entityManager.createNativeQuery("""
        select (select count(*) from products where active=true),
               (select count(*) from warehouses where active=true),
               (select coalesce(sum(sl.quantity*p.unit_price),0) from stock_levels sl join products p on p.id=sl.product_id),
               (select coalesce(sum(total_amount),0) from sales_orders where status='COMPLETED' and completed_at >= current_date and completed_at < current_date + interval '1 day'),
               (select count(*) from products p where p.active=true and coalesce((select sum(sl.quantity) from stock_levels sl where sl.product_id=p.id),0) <= p.reorder_level)
        """).getSingleResult();
    return new OperationalDashboardResponse(number(row[0]).longValue(), number(row[1]).longValue(), decimal(row[2]), decimal(row[3]), number(row[4]).longValue());
  }

  @Transactional(readOnly = true)
  public List<DashboardActivityResponse> recentMovements() {
    @SuppressWarnings("unchecked")
    List<Object[]> rows = entityManager.createNativeQuery("""
        select sm.movement_type, p.name,
               concat(w.name, ' · ', case when sm.quantity_change > 0 then '+' else '' end,
                      sm.quantity_change, coalesce(' · ' || nullif(sm.reference, ''), '')),
               sm.created_at
        from stock_movements sm
        join products p on p.id=sm.product_id
        join warehouses w on w.id=sm.warehouse_id
        order by sm.created_at desc
        limit 6
        """).getResultList();
    return rows.stream().map(this::activity).toList();
  }

  @Transactional(readOnly = true)
  public List<DashboardActivityResponse> recentBusinessActivity() {
    @SuppressWarnings("unchecked")
    List<Object[]> rows = entityManager.createNativeQuery("""
        select event_type, title, detail, occurred_at from (
          select 'SALE' event_type, so.order_number title,
                 concat(c.company_name, ' · ', so.status, ' · ', so.total_amount) detail,
                 so.updated_at occurred_at
          from sales_orders so join customers c on c.id=so.customer_id
          union all
          select 'PURCHASE', po.order_number,
                 concat(s.company_name, ' · ', po.status, ' · ', po.total_amount), po.updated_at
          from purchase_orders po join suppliers s on s.id=po.supplier_id
          union all
          select 'TRANSFER', wt.transfer_number,
                 concat(sw.name, ' → ', dw.name, ' · ', wt.status), wt.updated_at
          from warehouse_transfers wt
          join warehouses sw on sw.id=wt.source_warehouse_id
          join warehouses dw on dw.id=wt.destination_warehouse_id
        ) activity order by occurred_at desc limit 6
        """).getResultList();
    return rows.stream().map(this::activity).toList();
  }

  @Transactional(readOnly = true)
  public List<InventoryReportRow> inventory(Long warehouseId, boolean lowStockOnly) {
    @SuppressWarnings("unchecked")
    List<Object[]> rows = entityManager.createNativeQuery("""
        select p.id,p.sku,p.name,w.id,w.name,sl.quantity,p.unit_price,(sl.quantity*p.unit_price),
               (sl.quantity <= p.reorder_level)
        from stock_levels sl join products p on p.id=sl.product_id join warehouses w on w.id=sl.warehouse_id
        where (cast(:warehouseId as bigint) is null or w.id=:warehouseId)
          and (:lowStockOnly=false or sl.quantity <= p.reorder_level)
        order by p.name,w.name
        """).setParameter("warehouseId", warehouseId).setParameter("lowStockOnly", lowStockOnly).getResultList();
    return rows.stream().map(r -> new InventoryReportRow(number(r[0]).longValue(), (String)r[1], (String)r[2], number(r[3]).longValue(), (String)r[4], decimal(r[5]), decimal(r[6]), decimal(r[7]), (Boolean)r[8])).toList();
  }

  @Transactional(readOnly = true)
  public SalesReportResponse sales(LocalDate from, LocalDate to) {
    validateRange(from,to);
    Object[] row=(Object[])entityManager.createNativeQuery("""
        select count(*),coalesce(sum(so.total_amount),0),
               coalesce(sum((select sum(soi.quantity) from sales_order_items soi where soi.sales_order_id=so.id)),0)
        from sales_orders so
        where so.status='COMPLETED' and so.order_date between :from and :to
        """).setParameter("from", Date.valueOf(from)).setParameter("to", Date.valueOf(to)).getSingleResult();
    return new SalesReportResponse(from,to,number(row[0]).longValue(),decimal(row[1]),decimal(row[2]));
  }

  @Transactional(readOnly = true)
  public List<MovementReportRow> movements(LocalDate from, LocalDate to) {
    validateRange(from,to);
    var fromInclusive = from.atStartOfDay().toInstant(ZoneOffset.UTC);
    var toExclusive = to.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
    @SuppressWarnings("unchecked") List<Object[]> rows=entityManager.createNativeQuery("""
        select movement_type,count(*),coalesce(sum(quantity_change),0) from stock_movements
        where created_at >= :from and created_at < :to group by movement_type order by movement_type
        """).setParameter("from", fromInclusive).setParameter("to", toExclusive).getResultList();
    return rows.stream().map(r -> new MovementReportRow((String)r[0],number(r[1]).longValue(),decimal(r[2]))).toList();
  }
  private void validateRange(LocalDate from,LocalDate to) { if(from==null||to==null||to.isBefore(from)) throw new BusinessRuleException("Report date range is invalid"); }
  private Number number(Object value) { return (Number)value; }
  private BigDecimal decimal(Object value) { return value instanceof BigDecimal b ? b : new BigDecimal(value.toString()); }
  private DashboardActivityResponse activity(Object[] row) {
    java.time.Instant occurredAt = switch (row[3]) {
      case java.time.Instant instant -> instant;
      case java.time.OffsetDateTime offset -> offset.toInstant();
      case java.sql.Timestamp timestamp -> timestamp.toInstant();
      default -> throw new IllegalArgumentException("Unsupported dashboard timestamp type");
    };
    return new DashboardActivityResponse(
        row[0].toString(), row[1].toString(), row[2].toString(), occurredAt);
  }
}
