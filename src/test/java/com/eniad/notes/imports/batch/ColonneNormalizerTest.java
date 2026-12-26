package com.eniad.notes.imports.batch;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class ColonneNormalizerTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Etud_Prénom   | etud_prenom",
            "Etud_Dép.     | etud_dep.",
            "  ANNEE   UNIVERSITAIRE  | annee universitaire",
            "Obj1_FrEX     | obj1_frex",
            "Français      | francais"})
    void retireAccentsEspacesEtMajuscules(String brut, String attendu) {
        assertThat(ColonneNormalizer.normaliser(brut)).isEqualTo(attendu);
    }

    @Test
    void garderLeCaractereIllisible() {
        assertThat(ColonneNormalizer.normaliser("Etud_Num\uFFFDr")).isEqualTo("etud_num\uFFFDr");
    }

    @Test
    void leCaractereIllisibleRemplaceUnCaractereAccentue() {
        assertThat(ColonneNormalizer.correspond("etud_pr\uFFFDnom", "etud_prenom")).isTrue();
        assertThat(ColonneNormalizer.correspond("num\uFFFD\uFFFDro pv", "numero pv")).isTrue();
        assertThat(ColonneNormalizer.correspond("etud_pr\uFFFDnom", "etud_nom")).isFalse();
    }

    @Test
    void nomTronqueEtDegradeCorrespondAuDebut() {
        // Etud_Num\uFFFDr est la forme lue dans l'exemple pour Etud_Numero.
        String lu = ColonneNormalizer.normaliser("Etud_Num\uFFFDr");
        assertThat(ColonneNormalizer.commencePar(lu, "etud_numero")).isTrue();
        assertThat(ColonneNormalizer.correspond(lu, "etud_numero")).isFalse();
        assertThat(ColonneNormalizer.commencePar(lu, "etud_nom")).isFalse();
    }

    @Test
    void lesCaracteresSpeciauxNeSontPasDesExpressionsRegulieres() {
        assertThat(ColonneNormalizer.correspond("note_ado/20", "note_ado/20")).isTrue();
        assertThat(ColonneNormalizer.correspond("etud_dep.", "etud_depx")).isFalse();
    }
}
