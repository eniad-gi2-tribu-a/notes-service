package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.integration.referentiel.ReferentielElements;
import com.eniad.notes.integration.referentiel.ReferentielElementsFactice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.eniad.notes.imports.controle.Lignes.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class ElementInconnuControleTest {

    private ReferentielElements referentiel;
    private ElementInconnuControle controle;
    private final ImportPv importPv = importPv();

    @BeforeEach
    void setUp() {
        referentiel = spy(new ReferentielElementsFactice());
        controle = new ElementInconnuControle(referentiel);
    }

    @Test
    void elementsConnusSansSignalement() {
        var ligne = note(note(ligne(importPv, 13, "123456"), "AIIR2105", "ADM SYS", "12", "V"),
                "AIIR2615", "Français", "12", null);

        assertThat(controle.controler(contexte(importPv, ligne))).isEmpty();
    }

    @Test
    void unSignalementParCodeInconnuSurSaPremiereLigne() {
        var l13 = note(note(ligne(importPv, 13, "123456"), "AIIR2105", "ADM SYS", "12", "V"),
                "AIIR9999", "INCONNU", "12", "V");
        var l14 = note(ligne(importPv, 14, "123457"), "AIIR9999", "INCONNU", "10", "V");

        var signalements = controle.controler(contexte(importPv, l13, l14));

        assertThat(signalements).singleElement().satisfies(s -> {
            assertThat(s.code()).isEqualTo(CodeAnomalie.ELEMENT_INCONNU);
            assertThat(s.ligneFichier()).isEqualTo(13);
            assertThat(s.message()).isEqualTo("Code ELP AIIR9999 (INCONNU) absent du référentiel (2 ligne(s))");
        });
    }

    @Test
    void leReferentielEstInterrogeUneFoisParCode() {
        var l13 = note(note(ligne(importPv, 13, "1"), "AIIR2105", "ADM SYS", "12", "V"), "AIIR2205", "INT RES", "12", "V");
        var l14 = note(note(ligne(importPv, 14, "2"), "AIIR2105", "ADM SYS", "12", "V"), "AIIR2205", "INT RES", "12", "V");

        controle.controler(contexte(importPv, l13, l14));

        verify(referentiel, times(2)).trouver(anyString());
    }
}
