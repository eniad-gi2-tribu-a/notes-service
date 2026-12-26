package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.ImportPv;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.eniad.notes.imports.controle.Lignes.*;
import static org.assertj.core.api.Assertions.assertThat;

class NoteInvalideControleTest {

    private final NoteInvalideControle controle = new NoteInvalideControle();
    private final ImportPv importPv = importPv();

    @Test
    void notesValidesSansSignalement() {
        var ligne = note(note(ligne(importPv, 13, "123456"), "AIIR2105", "ADM SYS", "12", "V"),
                "AIIR2505", "RECH OPER", "0", "NV");

        assertThat(controle.controler(contexte(importPv, ligne))).isEmpty();
    }

    @Test
    void noteNonNumerique() {
        var ligne = note(ligne(importPv, 13, "123456"), "AIIR2505", "RECH OPER", "ABS", "NV");

        assertThat(controle.controler(contexte(importPv, ligne))).singleElement().satisfies(s -> {
            assertThat(s.code()).isEqualTo(CodeAnomalie.NOTE_INVALIDE);
            assertThat(s.ligneFichier()).isEqualTo(13);
            assertThat(s.message()).contains("AIIR2505", "RECH OPER", "« ABS »");
        });
    }

    @Test
    void noteHorsBornes() {
        var ligne = note(ligne(importPv, 14, "123456"), "AIIR2505", "RECH OPER", "21", "V");

        assertThat(controle.controler(contexte(importPv, ligne))).singleElement()
                .satisfies(s -> assertThat(s.message()).contains("« 21 »", "entre 0 et 20"));
    }

    @Test
    void noteAbsente() {
        var ligne = note(ligne(importPv, 15, "123456"), "AIIR2505", "RECH OPER", null, null);

        assertThat(controle.controler(contexte(importPv, ligne))).singleElement()
                .satisfies(s -> assertThat(s.message()).isEqualTo("Note de AIIR2505 (RECH OPER) absente"));
    }

    @Test
    void noteDeSemestreInvalideOuAbsente() {
        var invalide = ligne(importPv, 13, "123456", "12,345");
        var absente = ligne(importPv, 14, "123457", null);

        List<Signalement> signalements = controle.controler(contexte(importPv, invalide, absente));

        assertThat(signalements).extracting(Signalement::ligneFichier).containsExactly(13, 14);
        assertThat(signalements.get(0).message()).contains("Note de semestre", "« 12,345 »");
        assertThat(signalements.get(1).message()).isEqualTo("Note de semestre absente");
    }

    @Test
    void unSignalementParNoteInvalide() {
        var ligne = note(note(note(ligne(importPv, 13, "123456"), "AIIR2105", "ADM SYS", "ABS", null),
                "AIIR2205", "INT RES", "12", "V"), "AIIR2305", "ING BDA", "-2", null);

        assertThat(controle.controler(contexte(importPv, ligne))).hasSize(2);
    }
}
