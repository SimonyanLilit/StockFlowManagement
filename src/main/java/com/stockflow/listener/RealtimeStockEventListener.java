package com.stockflow.listener;

import com.stockflow.dto.response.RealtimeEventResponse;
import com.stockflow.event.StockChangedEvent;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import com.stockflow.service.NotificationService;
import com.stockflow.domain.enums.RoleName;

import java.util.EnumSet;

/**
 * Broadcasts stock events only after their owning transaction commits.
 */
@Component
public class RealtimeStockEventListener {
    private static final Logger log = LoggerFactory.getLogger(RealtimeStockEventListener.class);
    private final SimpMessagingTemplate messaging;
    private final NotificationService notifications;

    public RealtimeStockEventListener(SimpMessagingTemplate messaging, NotificationService notifications) {
        this.messaging = messaging;
        this.notifications = notifications;
    }

    /**
     * Broadcasts committed stock changes and creates durable low-stock notifications when needed.
     *
     * @param event committed stock-change event
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onStockChanged(StockChangedEvent event) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("productId", event.productId());
        data.put("productSku", event.productSku());
        data.put("warehouseId", event.warehouseId());
        data.put("warehouseName", event.warehouseName());
        data.put("movementType", event.movementType().name());
        data.put("quantityChange", event.quantityChange());
        data.put("quantityAfter", event.quantityAfter());
        RealtimeEventResponse message = RealtimeEventResponse.of("STOCK_CHANGED", data);
        messaging.convertAndSend("/topic/inventory", message);
        messaging.convertAndSend("/topic/dashboard", message);
        messaging.convertAndSend("/topic/activity", message);
        log.debug("Stock event broadcast productId={} warehouseId={} type={}",
                event.productId(), event.warehouseId(), event.movementType());
        if (event.quantityAfter().compareTo(event.reorderLevel()) <= 0) {
            data.put("reorderLevel", event.reorderLevel());
            messaging.convertAndSend("/topic/low-stock", RealtimeEventResponse.of("LOW_STOCK", data));
            notifications.notifyRoles(EnumSet.of(RoleName.ADMIN, RoleName.MANAGER), "Low stock",
                    event.productSku() + " at " + event.warehouseName() + " has " + event.quantityAfter() + " remaining", "LOW_STOCK");
            log.warn("Low stock detected productId={} warehouseId={} quantity={} reorderLevel={}",
                    event.productId(), event.warehouseId(), event.quantityAfter(), event.reorderLevel());
        }
    }
}
