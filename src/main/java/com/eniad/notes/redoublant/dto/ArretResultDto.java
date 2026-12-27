package com.eniad.notes.redoublant.dto;

import java.time.Instant;

public record ArretResultDto(
        String anneeUniversitaire,
        String filiereCode,
        Instant dateArret,
        String auteur,
        int nombreRedoublants
) {}