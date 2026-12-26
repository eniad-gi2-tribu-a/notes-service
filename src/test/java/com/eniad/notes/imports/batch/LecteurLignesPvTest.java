package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.PvTestData;
import com.eniad.notes.imports.batch.LecteurLignesPv.LigneLue;
import com.eniad.notes.imports.batch.LecteurLignesPv.NoteLue;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LecteurLignesPvTest {

    private static List<LigneLue> lire(String texte) {
        return LecteurLignesPv.lire(texte, AnalyseurEntete.analyser(texte));
    }

    @Nested
    class FichierExemple {

        private final List<LigneLue> lignes = lire(DetecteurEncodage.decoder(PvTestData.exemple()).texte());

        @Test
        void vingtDeuxLignesDe13A34() {
            assertThat(lignes).hasSize(22);
            assertThat(lignes.get(0).ligneFichier()).isEqualTo(13);
            assertThat(lignes.get(21).ligneFichier()).isEqualTo(34);
        }

        @Test
        void cellulesNettoyees() {
            assertThat(lignes).allSatisfy(l -> {
                assertThat(l.etudiantNumero()).isEqualTo("123456");
                assertThat(l.nom()).isEqualTo("Nom");
                assertThat(l.prenom()).isEqualTo("Prenom");
                assertThat(l.noteSemestre()).isEqualByComparingTo("12.00");
                assertThat(l.resultat()).isEqualTo("V");
            });
        }

        @Test
        void dixNotesParLigne() {
            NoteLue premiere = lignes.get(0).notes().get(0);
            assertThat(lignes).allSatisfy(l -> assertThat(l.notes()).hasSize(10));
            assertThat(premiere.rang()).isEqualTo(1);
            assertThat(premiere.elementCode()).isEqualTo("AIIR2105");
            assertThat(premiere.libelle()).isEqualTo("ADM SYS");
            assertThat(premiere.valeur()).isEqualByComparingTo("12");
            assertThat(premiere.resultat()).isEqualTo("V");
        }

        @Test
        void ligne24RechOperA3() {
            LigneLue ligne24 = lignes.stream().filter(l -> l.ligneFichier() == 24).findFirst().orElseThrow();
            NoteLue rechOper = ligne24.notes().get(4);

            assertThat(rechOper.elementCode()).isEqualTo("AIIR2505");
            assertThat(rechOper.libelle()).isEqualTo("RECH OPER");
            assertThat(rechOper.valeurBrute()).isEqualTo("3");
            assertThat(rechOper.valeur()).isEqualByComparingTo("3.00");
            assertThat(rechOper.resultat()).isEqualTo("V");
        }

        @Test
        void resultatVideDesElementsDuModuleLtcEstNull() {
            // Francais (AIIR2615) et Anglais (AIIR2625) n'ont pas de resultat dans Digit Round.
            assertThat(lignes.get(0).notes().get(6).elementCode()).isEqualTo("AIIR2615");
            assertThat(lignes.get(0).notes().get(6).resultat()).isNull();
        }

        @Test
        void espacesSuperflusSurLes22Lignes() {
            assertThat(lignes).allSatisfy(l -> assertThat(l.champsAvecEspaces()).contains("nom"));
            // Ligne 13 : "Nom ", "Prenom ", "CASABLANCA "
            assertThat(lignes.get(0).champsAvecEspaces()).containsExactly("nom", "prénom", "ville");
            // Ligne 14 : seulement "Nom "
            assertThat(lignes.get(1).champsAvecEspaces()).containsExactly("nom");
        }
    }

    @Test
    void ligneSansEspaceSuperflu() {
        List<LigneLue> lignes = lire(PvTestData.pv()
                .etudiant("123478", "ALAMI", "Sara", "RABAT", "14.25", "15", "13.5")
                .texte());

        assertThat(lignes).singleElement().satisfies(l -> {
            assertThat(l.aDesEspacesSuperflus()).isFalse();
            assertThat(l.noteSemestre()).isEqualByComparingTo("14.25");
            assertThat(l.notes()).extracting(NoteLue::valeur)
                    .containsExactly(new BigDecimal("15.00"), new BigDecimal("13.50"));
        });
    }

    @Test
    void espacesEnDebutEnFinEtDoublesSontSupprimes() {
        List<LigneLue> lignes = lire(PvTestData.pv()
                .etudiant(" 123478 ", "  EL   ALAMI", "Sara", "RABAT  ", "14")
                .texte());

        assertThat(lignes).singleElement().satisfies(l -> {
            assertThat(l.etudiantNumero()).isEqualTo("123478");
            assertThat(l.nom()).isEqualTo("EL ALAMI");
            assertThat(l.champsAvecEspaces()).containsExactly("nom", "ville");
        });
    }

    @Test
    void blocSansCodeIgnore() {
        List<LigneLue> lignes = lire(PvTestData.pv().blocs(3)
                .etudiant("123478", "ALAMI", "Sara", "RABAT", "14", "15", null, "11")
                .texte());

        assertThat(lignes.get(0).notes()).extracting(NoteLue::rang).containsExactly(1, 3);
    }

    @Test
    void noteInvalideGardeeEnTexteAvecValeurNulle() {
        List<LigneLue> lignes = lire(PvTestData.pv()
                .etudiant("123478", "ALAMI", "Sara", "RABAT", "ABS", "ABS", "25")
                .texte());

        LigneLue ligne = lignes.get(0);
        assertThat(ligne.noteSemestreBrute()).isEqualTo("ABS");
        assertThat(ligne.noteSemestre()).isNull();
        assertThat(ligne.notes()).extracting(NoteLue::valeurBrute).containsExactly("ABS", "25");
        assertThat(ligne.notes()).extracting(NoteLue::valeur).containsOnlyNulls();
    }

    @Test
    void lignesVidesEtLigneCourteNeBloquentPas() {
        List<LigneLue> lignes = lire(PvTestData.pv()
                .ligne("\t")
                .ligne("")
                .ligne("123479\tBENNANI")
                .etudiant("123478", "ALAMI", "Sara", "RABAT", "14")
                .texte());

        assertThat(lignes).hasSize(2);
        assertThat(lignes.get(0)).satisfies(l -> {
            assertThat(l.etudiantNumero()).isEqualTo("123479");
            assertThat(l.nom()).isEqualTo("BENNANI");
            assertThat(l.prenom()).isNull();
            assertThat(l.notes()).isEmpty();
        });
    }

    @ParameterizedTest
    @CsvSource({"12, 12.00", "12.5, 12.50", "'12,5', 12.50", "0, 0.00", "20, 20.00", "20.00, 20.00", "07, 7.00"})
    void convertitLesNotes(String brut, String attendu) {
        assertThat(LecteurLignesPv.convertirNote(brut)).isEqualTo(new BigDecimal(attendu));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ABS", "20.01", "21", "-1", "12.345", "1e1", "12.", " 12"})
    void rejetteLesNotesInvalides(String brut) {
        assertThat(LecteurLignesPv.convertirNote(brut)).isNull();
    }
}
