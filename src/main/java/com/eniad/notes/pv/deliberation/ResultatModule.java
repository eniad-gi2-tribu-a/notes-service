package com.eniad.notes.pv.deliberation;

import java.math.BigDecimal;
import java.util.Objects;

public record ResultatModule(
        String codeModule,
        BigDecimal moyenne,
        Decision decision
) {

    public enum Decision {
        VALIDE,
        COMPENSE,
        NON_VALIDE,
        ELIMINATOIRE
    }

    public ResultatModule {
        Objects.requireNonNull(codeModule, "Le code du module est obligatoire");
        Objects.requireNonNull(moyenne, "La moyenne est obligatoire");
        Objects.requireNonNull(decision, "La decision est obligatoire");
    }
}