package com.eniad.notes.imports.controle;

import com.eniad.notes.etudiant.EtudiantConnuRepository;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.ImportPv;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static com.eniad.notes.imports.controle.Lignes.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class EtudiantInconnuControleTest {

    private EtudiantConnuRepository etudiants;
    private EtudiantInconnuControle controle;
    private final ImportPv importPv = importPv();

    @BeforeEach
    void setUp() {
        etudiants = mock(EtudiantConnuRepository.class);
        when(etudiants.numerosConnus(any())).thenReturn(Set.of("123456"));
        controle = new EtudiantInconnuControle(etudiants);
    }

    @Test
    void etudiantConnuSansSignalement() {
        assertThat(controle.controler(contexte(importPv, ligne(importPv, 13, "123456")))).isEmpty();
    }

    @Test
    void numeroInconnu() {
        var signalements = controle.controler(contexte(importPv,
                ligne(importPv, 13, "123456"), ligne(importPv, 14, "999999")));

        assertThat(signalements).singleElement().satisfies(s -> {
            assertThat(s.code()).isEqualTo(CodeAnomalie.ETUDIANT_INCONNU);
            assertThat(s.ligneFichier()).isEqualTo(14);
            assertThat(s.message()).contains("999999");
        });
    }

    @Test
    void numeroAbsentSansInterrogerLaBase() {
        var signalements = controle.controler(contexte(importPv, ligne(importPv, 13, null)));

        assertThat(signalements).singleElement()
                .satisfies(s -> assertThat(s.message()).isEqualTo("Numéro d'étudiant absent"));
        verifyNoInteractions(etudiants);
    }

    @Test
    void leNumeroRattacheRemplaceLeNumeroLu() {
        var ligne = ligne(importPv, 14, "999999");
        ligne.rattacher("123456");

        assertThat(controle.controler(contexte(importPv, ligne))).isEmpty();
    }

    @Test
    void uneSeuleRequetePourLesNumerosDistincts() {
        controle.controler(contexte(importPv,
                ligne(importPv, 13, "123456"), ligne(importPv, 14, "123456"), ligne(importPv, 15, "999999")));

        verify(etudiants).numerosConnus(List.of("123456", "999999"));
    }
}
