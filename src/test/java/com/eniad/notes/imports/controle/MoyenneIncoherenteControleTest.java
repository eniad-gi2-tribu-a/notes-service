package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.integration.referentiel.ElementReferentiel;
import com.eniad.notes.integration.referentiel.ElementReferentiel.Nature;
import com.eniad.notes.integration.referentiel.ReferentielElements;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static com.eniad.notes.imports.controle.Lignes.*;
import static org.assertj.core.api.Assertions.assertThat;

class MoyenneIncoherenteControleTest {

    /** M1 et M2 sont des modules ; E1 est un element de M2 ; M3 a un coefficient 2. */
    private static final Map<String, ElementReferentiel> ELEMENTS = Map.of(
            "M1", new ElementReferentiel("M1", "MODULE 1", Nature.MODULE, null, BigDecimal.ONE),
            "M2", new ElementReferentiel("M2", "MODULE 2", Nature.MODULE, null, BigDecimal.ONE),
            "E1", new ElementReferentiel("E1", "ELEMENT 1", Nature.ELEMENT, "M2", BigDecimal.ONE),
            "M3", new ElementReferentiel("M3", "MODULE 3", Nature.MODULE, null, BigDecimal.valueOf(2)));

    private final ReferentielElements referentiel = code -> Optional.ofNullable(ELEMENTS.get(code));
    private final MoyenneIncoherenteControle controle = new MoyenneIncoherenteControle(referentiel);
    private final ImportPv importPv = importPv();

    private LigneImport ligne(int n, String noteSemestre, String m1, String m2) {
        return note(note(Lignes.ligne(importPv, n, "1234" + n, noteSemestre), "M1", "MODULE 1", m1, "V"),
                "M2", "MODULE 2", m2, "V");
    }

    @Test
    void moyenneCoherenteSansSignalement() {
        assertThat(controle.controler(contexte(importPv, ligne(13, "13.00", "12", "14")))).isEmpty();
    }

    @Test
    void lesElementsDUnModuleNeComptentPas() {
        var l = note(ligne(13, "13.00", "12", "14"), "E1", "ELEMENT 1", "0", null);

        assertThat(controle.controler(contexte(importPv, l))).isEmpty();
    }

    @Test
    void coefficientsAppliques() {
        // (10 x 2 + 16 x 1) / 3 = 12
        var l = note(note(Lignes.ligne(importPv, 13, "1", "12.00"), "M3", "MODULE 3", "10", "V"),
                "M1", "MODULE 1", "16", "V");

        assertThat(controle.controler(contexte(importPv, l))).isEmpty();
    }

    @Test
    void ecartSurUneLigne() {
        var signalements = controle.controler(contexte(importPv,
                ligne(13, "13.00", "12", "14"), ligne(14, "15.00", "12", "14")));

        assertThat(signalements).singleElement().satisfies(s -> {
            assertThat(s.code()).isEqualTo(CodeAnomalie.MOYENNE_INCOHERENTE);
            assertThat(s.ligneFichier()).isEqualTo(14);
            assertThat(s.message()).isEqualTo("Note de semestre du fichier 15.00, moyenne recalculée 13.00");
        });
    }

    @Test
    void ecartDeUnCentiemeToleré() {
        // (12 + 12.25) / 2 = 12.125, arrondi 12.13 ; Digit Round peut ecrire 12.12
        assertThat(controle.controler(contexte(importPv, ligne(13, "12.12", "12", "12.25")))).isEmpty();
        assertThat(controle.controler(contexte(importPv, ligne(13, "12.11", "12", "12.25")))).hasSize(1);
    }

    @Test
    void noteIdentiqueSurToutesLesLignesAlorsQueLesMoyennesVarient() {
        var signalements = controle.controler(contexte(importPv,
                ligne(13, "12.00", "12", "12"), ligne(14, "12.00", "12", "10"), ligne(15, "12.00", "12", "14")));

        assertThat(signalements).singleElement().satisfies(s -> {
            assertThat(s.ligneFichier()).isNull();
            assertThat(s.message()).isEqualTo(
                    "Note de semestre identique (12.00) sur les 3 lignes alors que les moyennes recalculées varient (de 11.00 à 13.00)");
        });
    }

    @Test
    void noteIdentiqueEtMoyennesIdentiquesMaisDifferentes() {
        // Les moyennes ne varient pas : un signalement par ligne.
        var signalements = controle.controler(contexte(importPv,
                ligne(13, "12.00", "14", "14"), ligne(14, "12.00", "14", "14")));

        assertThat(signalements).extracting(Signalement::ligneFichier).containsExactly(13, 14);
    }

    @Test
    void ligneNonRecalculableIgnoree() {
        var noteInvalide = ligne(13, "13.00", "ABS", "14");
        var moduleInconnu = note(Lignes.ligne(importPv, 14, "2", "18.00"), "X9", "INCONNU", "12", "V");
        var semestreInvalide = ligne(15, "ABS", "12", "14");

        assertThat(controle.controler(contexte(importPv, noteInvalide, moduleInconnu, semestreInvalide))).isEmpty();
    }
}
