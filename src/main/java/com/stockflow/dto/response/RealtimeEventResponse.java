package com.stockflow.dto.response;

import java.time.Instant;
import java.util.Map;

/**
 * Stable wire contract for live client events.
 */
public record RealtimeEventResponse(String type, Instant occurredAt, Map<String, Object> data) {
    public static RealtimeEventResponse of(String type, Map<String, Object> data) {
        return new RealtimeEventResponse(type, Instant.now(), Map.copyOf(data));
    }
}
