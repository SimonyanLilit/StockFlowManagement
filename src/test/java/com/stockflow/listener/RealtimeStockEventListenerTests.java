package com.stockflow.listener;

import static org.mockito.Mockito.*;

import com.stockflow.domain.enums.MovementType;
import com.stockflow.dto.response.RealtimeEventResponse;
import com.stockflow.event.StockChangedEvent;
import com.stockflow.service.NotificationService;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

class RealtimeStockEventListenerTests {
    private final SimpMessagingTemplate messaging = mock(SimpMessagingTemplate.class);
    private final NotificationService notifications = mock(NotificationService.class);
    private final RealtimeStockEventListener listener = new RealtimeStockEventListener(messaging, notifications);

    @Test
    void broadcastsDashboardAndCreatesDurableAlertAtThreshold() {
        listener.onStockChanged(new StockChangedEvent(1L, "SKU-1", 2L, "Main", MovementType.SALE,
                new BigDecimal("-2"), new BigDecimal("3"), new BigDecimal("3")));

        verify(messaging).convertAndSend(eq("/topic/dashboard"), any(RealtimeEventResponse.class));
        verify(messaging).convertAndSend(eq("/topic/low-stock"), any(RealtimeEventResponse.class));
        verify(notifications).notifyRoles(any(), eq("Low stock"), contains("SKU-1"), eq("LOW_STOCK"));
    }

    @Test
    void doesNotAlertWhenStockRemainsAboveThreshold() {
        listener.onStockChanged(new StockChangedEvent(1L, "SKU-1", 2L, "Main", MovementType.RECEIPT,
                BigDecimal.ONE, new BigDecimal("4"), new BigDecimal("3")));
        verify(messaging, never()).convertAndSend(eq("/topic/low-stock"), any(Object.class));
        verifyNoInteractions(notifications);
    }
}
