package com.eniad.notes.integration.kafka.producer;

import com.eniad.notes.integration.kafka.Topics;
import com.eniad.notes.redoublant.dto.RedoublantsArretesEvent;

import org.springframework.stereotype.Component;

@Component
public class RedoublantEventPublisher {

    private final EventPublisher eventPublisher;

    public RedoublantEventPublisher(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void publier(RedoublantsArretesEvent event) {

        String key = event.anneeUniversitaire()
                + "-" + event.filiereCode();

        eventPublisher.publier(
                Topics.REDOUBLANTS_ARRETES,
                key,
                event
        );
    }
}