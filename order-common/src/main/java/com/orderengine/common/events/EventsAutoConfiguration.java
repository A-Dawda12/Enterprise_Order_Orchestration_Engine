package com.orderengine.common.events;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@EnableConfigurationProperties(EventsProperties.class)
@AutoConfiguration(afterName = "org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration")
public class EventsAutoConfiguration {

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnProperty(prefix = "orderengine.events", name = "enabled", havingValue = "true")
    static class KafkaEvents {

        @Bean
        NewTopic orderEngineEventsTopic(EventsProperties properties) {
            return TopicBuilder.name(requireTopic(properties))
                    .partitions(properties.getPartitions())
                    .replicas(1)
                    .build();
        }

        @Bean
        @ConditionalOnMissingBean(EventPublisher.class)
        EventPublisher kafkaEventPublisher(
                KafkaTemplate<String, String> kafkaTemplate,
                ObjectMapper objectMapper,
                EventsProperties properties,
                Environment environment
        ) {
            String source = environment.getProperty("spring.application.name", "order-engine");
            return new KafkaEventPublisher(kafkaTemplate, objectMapper, requireTopic(properties), source);
        }

        private static String requireTopic(EventsProperties properties) {
            if(properties.getTopic() == null || properties.getTopic().isBlank()) {
                throw new IllegalStateException("Missing required property: orderengine.events.topic = true");
            }
            return properties.getTopic();
        }
    }

    @Bean
    @ConditionalOnMissingBean(EventPublisher.class)
    EventPublisher noOpEventPublisher() {
        log.info("orderengine.events.enabled=false, using NoOpEventPublisher");
        return ((eventType, orderId, data) -> {

        });
    }
}
