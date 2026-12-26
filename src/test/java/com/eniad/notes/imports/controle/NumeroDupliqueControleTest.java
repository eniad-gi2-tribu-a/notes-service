package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.ImportPv;
import org.junit.jupiter.api.Test;

import static com.eniad.notes.imports.controle.Lignes.*;
import static org.assertj.core.api.Assertions.assertThat;

class NumeroDupliqueControleTest {

    private final NumeroDupliqueControle controle = new NumeroDupliqueControle();
    private final ImportPv importPv = importPv();

    @Test
    void numerosDistinctsSansSignalement() {
        assertThat(controle.controler(contexte(importPv,
                ligne(importPv, 13, "123456"), ligne(importPv, 14, "123457")))).isEmpty();
    }

    @Test
    void unSignalementParNumeroDuplique() {
        var signalements = controle.controler(contexte(importPv,
                ligne(importPv, 13, "123456"), ligne(importPv, 14, "123457"),
                ligne(importPv, 15, "123456"), ligne(importPv, 16, "123456")));

        assertThat(signalements).singleElement().satisfies(s -> {
            assertThat(s.code()).isEqualTo(CodeAnomalie.NUMERO_DUPLIQUE);
            assertThat(s.ligneFichier()).isEqualTo(13);
            assertThat(s.message()).isEqualTo("Le numéro 123456 apparaît sur 3 lignes (13, 15, 16)");
        });
    }

    @Test
    void lesRattachementsLeventLeDoublon() {
        var l13 = ligne(importPv, 13, "123456");
        var l14 = ligne(importPv, 14, "123456");
        l14.rattacher("123478");

        assertThat(controle.controler(contexte(importPv, l13, l14))).isEmpty();
    }

    @Test
    void lesLignesSansNumeroNeSontPasDesDoublons() {
        assertThat(controle.controler(contexte(importPv,
                ligne(importPv, 13, null), ligne(importPv, 14, null)))).isEmpty();
    }
}
