
package com.eniad.notes.note.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ReclamationEvent(
        UUID eventId,
        String type,
        Integer version,
        Instant occurredAt,
        String source,
        Payload payload
) {
    public record Payload(
            Long reclamationId,
            String numero,
            Long pvId,
            String elementCode,
            BigDecimal nouvelleNote,
            String enseignantMatricule,
            String reponse
    ) {}
}
