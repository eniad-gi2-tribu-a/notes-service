package com.eniad.notes.integration.kafka.producer;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Component //create and manage an object of this class
public class EventPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(EventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public EventPublisher(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publier(String topic, String key, Object event) {

        kafkaTemplate.send(topic, key, event)
                .whenComplete((result, exception) -> {

                    if (exception != null) {
                        log.error("Erreur lors de la publication sur le topic {}",
                                topic, exception);
                    } else {
                        log.info("Événement publié sur le topic {}", topic);
                    }
                });
    }
}