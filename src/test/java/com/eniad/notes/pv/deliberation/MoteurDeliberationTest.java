package com.eniad.notes.pv.deliberation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoteurDeliberationTest {

    private MoteurDeliberation moteur;

    @BeforeEach
    void setUp() {
        SeuilsDeliberation seuils = new SeuilsDeliberation();
        moteur = new MoteurDeliberation(seuils);
    }

    @Test
    void doitValiderUnModuleAvecMoyenneSuperieureOuEgaleA12() {
        ResultatModule resultat = moteur.calculerResultat(
                "MODULE01",
                new BigDecimal("14"),
                new BigDecimal("14")
        );

        assertEquals(ResultatModule.Decision.VALIDE, resultat.decision());
    }

    @Test
    void doitCompenserUnModuleSiMoyenneSemestreSuperieureOuEgaleA10() {
        ResultatModule resultat = moteur.calculerResultat(
                "MODULE01",
                new BigDecimal("8"),
                new BigDecimal("11")
        );

        assertEquals(ResultatModule.Decision.COMPENSE, resultat.decision());
    }

    @Test
    void doitRefuserUnModuleSiMoyenneSemestreInferieureA10() {
        ResultatModule resultat = moteur.calculerResultat(
                "MODULE01",
                new BigDecimal("8"),
                new BigDecimal("9")
        );

        assertEquals(ResultatModule.Decision.NON_VALIDE, resultat.decision());
    }

    @Test
    void doitEliminerUnModuleSiMoyenneInferieureA5() {
        ResultatModule resultat = moteur.calculerResultat(
                "MODULE01",
                new BigDecimal("4"),
                new BigDecimal("14")
        );

        assertEquals(ResultatModule.Decision.ELIMINATOIRE, resultat.decision());
    }
}
