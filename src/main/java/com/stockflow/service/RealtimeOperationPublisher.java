package com.stockflow.service;

import com.stockflow.dto.response.RealtimeEventResponse;

import java.util.Map;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Publishes operation changes after the transactional service call has returned successfully.
 */
@Component
public class RealtimeOperationPublisher {
    private static final Logger log = LoggerFactory.getLogger(RealtimeOperationPublisher.class);
    private final SimpMessagingTemplate messaging;

    public RealtimeOperationPublisher(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    /**
     * Broadcasts a completed order-status transition to activity and dashboard subscribers.
     *
     * @param domain business domain that produced the transition
     * @param id     identifier of the changed record
     * @param number human-readable record number
     * @param status resulting workflow status
     */
    public void orderStatus(String domain, Long id, String number, String status) {
        RealtimeEventResponse event = RealtimeEventResponse.of("ORDER_STATUS_CHANGED",
                Map.of("domain", domain, "id", id, "number", number, "status", status));
        messaging.convertAndSend("/topic/activity", event);
        messaging.convertAndSend("/topic/dashboard", event);
        log.debug("Order status event published domain={} id={} status={}", domain, id, status);
    }
}
