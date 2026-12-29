package com.eniad.notes.integration.kafka.producer;

import com.eniad.notes.integration.kafka.Topics;
import com.eniad.notes.note.dto.NoteModifieeEvent;

import org.springframework.stereotype.Component;

@Component
public class NoteModifieeEventPublisher {

    private final EventPublisher eventPublisher;

    public NoteModifieeEventPublisher(EventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void publier(NoteModifieeEvent event) {

        if (event == null || event.payload() == null) {
            throw new IllegalArgumentException(
                    "L'événement NoteModifiee est obligatoire."
            );
        }

        String key = event.payload().numero();

        eventPublisher.publier(
                Topics.NOTE_MODIFIEE,
                key,
                event
        );
    }
}