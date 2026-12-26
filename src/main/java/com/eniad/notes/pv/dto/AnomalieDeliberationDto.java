package com.eniad.notes.pv.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record AnomalieDeliberationDto(
        Long id,
        String etudiantNumero,
        String moduleCode,
        String elementCode,
        BigDecimal note,
        String code,
        String gravite,
        String message,
        boolean resolue,
        Instant dateDetection
) {
}