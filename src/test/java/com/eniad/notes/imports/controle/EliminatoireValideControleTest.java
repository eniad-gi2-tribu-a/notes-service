package com.eniad.notes.imports.controle;

import com.eniad.notes.config.EniadProperties;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.ImportPv;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;

import static com.eniad.notes.imports.controle.Lignes.*;
import static org.assertj.core.api.Assertions.assertThat;

class EliminatoireValideControleTest {

    private final EniadProperties properties = new EniadProperties();
    private final EliminatoireValideControle controle = new EliminatoireValideControle(properties);
    private final ImportPv importPv = importPv();

    @Test
    void noteSousLeSeuilValideeSignalee() {
        var ligne = note(note(ligne(importPv, 24, "123456"), "AIIR2105", "ADM SYS", "12", "V"),
                "AIIR2505", "RECH OPER", "3", "V");

        assertThat(controle.controler(contexte(importPv, ligne))).singleElement().satisfies(s -> {
            assertThat(s.code()).isEqualTo(CodeAnomalie.ELIMINATOIRE_VALIDE);
            assertThat(s.ligneFichier()).isEqualTo(24);
            assertThat(s.message()).isEqualTo(
                    "RECH OPER (AIIR2505) : 3/20, sous le seuil éliminatoire de 5, mais validé « V » dans Digit Round");
        });
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {
            "3,    V,    true",
            "4.99, V,    true",
            "0,    v,    true",
            "5,    V,    false",
            "5.00, V,    false",
            "3,    NV,   false",
            "3,    NULL, false",
            "ABS,  V,    false"})
    void seuilEtResultat(String note, String resultat, boolean signale) {
        var ligne = note(ligne(importPv, 13, "123456"), "AIIR2505", "RECH OPER", note, resultat);

        assertThat(controle.controler(contexte(importPv, ligne))).hasSize(signale ? 1 : 0);
    }

    @Test
    void seuilParametrable() {
        properties.getDeliberation().setSeuilEliminatoire(BigDecimal.valueOf(6));
        var ligne = note(ligne(importPv, 13, "123456"), "AIIR2505", "RECH OPER", "5.5", "V");

        assertThat(controle.controler(contexte(importPv, ligne))).hasSize(1);
    }
}
