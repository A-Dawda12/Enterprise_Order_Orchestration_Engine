package com.orderengine.common.events;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "orderengine.events")
public class EventsProperties {

    private boolean enabled = false;
    private String topic;
    private int partitions = 3;

}
