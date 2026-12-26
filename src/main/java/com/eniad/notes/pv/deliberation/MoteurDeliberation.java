package com.eniad.notes.pv.deliberation;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Objects;

@Component
public class MoteurDeliberation {

    private final SeuilsDeliberation seuils;

    public MoteurDeliberation(SeuilsDeliberation seuils) {
        this.seuils = Objects.requireNonNull(seuils);
    }

    public ResultatModule calculerResultat(
            String codeModule,
            BigDecimal moyenneModule,
            BigDecimal moyenneSemestre
    ) {
        Objects.requireNonNull(moyenneModule, "La moyenne du module est obligatoire");
        Objects.requireNonNull(moyenneSemestre, "La moyenne du semestre est obligatoire");

        ResultatModule.Decision decision;

        if (moyenneModule.compareTo(seuils.getSeuilEliminatoire()) < 0) {
            decision = ResultatModule.Decision.ELIMINATOIRE;

        } else if (moyenneModule.compareTo(seuils.getSeuilValidation()) >= 0) {
            decision = ResultatModule.Decision.VALIDE;

        } else if (moyenneSemestre.compareTo(seuils.getSeuilCompensationSemestre()) >= 0) {
            decision = ResultatModule.Decision.COMPENSE;

        } else {
            decision = ResultatModule.Decision.NON_VALIDE;
        }

        return new ResultatModule(codeModule, moyenneModule, decision);
    }
}