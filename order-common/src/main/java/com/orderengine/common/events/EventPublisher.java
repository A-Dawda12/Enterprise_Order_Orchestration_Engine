package com.orderengine.common.events;

public interface EventPublisher {

    void publish(String eventType, String orderId, Object data);
}
