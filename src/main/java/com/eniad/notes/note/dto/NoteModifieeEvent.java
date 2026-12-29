package com.eniad.notes.note.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record NoteModifieeEvent(
        UUID eventId,
        String type,
        Integer version,
        Instant occurredAt,
        String source,
        Payload payload
) {
    public record Payload(
            Long noteId,
            Long pvId,
            String anneeUniversitaire,
            String semestre,
            String numero,
            String elementCode,
            BigDecimal ancienneNote,
            BigDecimal nouvelleNote,
            String origine,
            Long reclamationId,
            String auteur,
            String motif,
            String resultatModule,
            BigDecimal moyenneSemestre,
            Boolean semestreValide
    ) {}
}