package com.orderengine.common.events;

import java.time.Instant;

public record EventEnvelope(
        String eventId,
        String eventType,
        Instant timestamp,
        String correlationId,
        String orderId,
        String source,
        Object data
) {
}
