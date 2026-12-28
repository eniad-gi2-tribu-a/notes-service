package com.eniad.notes.redoublant.dto;

import java.math.BigDecimal;

public record ModuleARepasseDto(
        String elementCode,
        String semestreCode,
        BigDecimal note,
        String resultat
) {}