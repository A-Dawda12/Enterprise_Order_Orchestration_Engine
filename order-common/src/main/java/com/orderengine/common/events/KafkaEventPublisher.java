package com.orderengine.common.events;

import com.orderengine.common.logging.MdcKeys;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.producer.Producer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.slf4j.MDC;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

@Slf4j
public class KafkaEventPublisher implements EventPublisher{

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;
    private final String source;

    public KafkaEventPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            ObjectMapper objectMapper,
            String topic,
            String source
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
        this.source = source;
    }

    @Override
    public void publish(String evenntType, String orderId, Object data) {
        EventEnvelope envelope = new EventEnvelope(
                UUID.randomUUID().toString(),
                evenntType,
                Instant.now(),
                MDC.get(MdcKeys.CORRELATION_ID),
                orderId,
                source,
                data
        );
        String json;
        try{
            json = objectMapper.writeValueAsString(envelope);
        } catch (Exception ex) {
            log.error("EVENNT SKIP topic={} eventType={} orderId={} reason= serialization: {}", topic, evenntType, orderId, ex.getMessage());
            return;
        }

        if(TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(envelope, json);
                }
            });
        }
        else{
            send(envelope, json);
        }
    }

    private void send(EventEnvelope envelope, String json) {
        ProducerRecord<String, String> record = new ProducerRecord<>(topic, envelope.orderId(), json);
        if(envelope.correlationId() != null){
            record.headers().add(
                    MdcKeys.CORRELATION_ID,
                    envelope.correlationId().getBytes());
        }
        try{
            kafkaTemplate.send(record).whenComplete((result, ex) ->{
                if(ex != null){
                    log.error("EVENT FAILED topic={} eventType={} orderId={} eventId={} reason={}",
                            topic, envelope.eventType(), envelope.orderId(), envelope.eventId(), ex.getMessage(), ex);
                }
                else{
                    log.info("EVENT SENT topic={} eventType={} orderId={} eventId={} partition={} offset={}",
                            topic, envelope.eventType(), envelope.orderId(), envelope.eventId(),
                    result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
                }
            });
        }
        catch (Exception ex){
            log.error("EVENT FAILED topic={} eventType={} orderId={} eventId={} reason={}",
                    topic, envelope.eventType(), envelope.orderId(), envelope.eventId(), ex.getMessage(), ex);
        }
    }
}
