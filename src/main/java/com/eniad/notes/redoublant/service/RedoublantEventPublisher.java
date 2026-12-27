package com.eniad.notes.redoublant.service;

import com.eniad.notes.redoublant.dto.RedoublantsArretesEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@Component
public class RedoublantEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(RedoublantEventPublisher.class);

    public static final String TOPIC = "redoublants-arretes";

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public RedoublantEventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publier(RedoublantsArretesEvent event) {
        String key = event.anneeUniversitaire() + "-" + event.filiereCode();
        try {
            kafkaTemplate.send(TOPIC, key, event);
        } catch (Exception e) {
            log.warn("Kafka non disponible, événement non publié (dev) : {}", e.getMessage());
        }
    }
}