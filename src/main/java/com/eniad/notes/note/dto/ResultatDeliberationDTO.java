package com.eniad.notes.note.dto;

import java.math.BigDecimal;

public record ResultatDeliberationDTO(
        Long etudiantId,
        BigDecimal moyenneGenerale,
        String decision,
        String mention,
        Integer creditsValides,
        Integer creditsTotal
) {
}