package com.eniad.notes.redoublant.dto;

import java.time.Instant;
import java.util.List;

public record RedoublantsArretesEvent(
        String anneeUniversitaire,
        String filiereCode,
        Instant dateArret,
        String auteur,
        List<RedoublantDto> redoublants
) {}