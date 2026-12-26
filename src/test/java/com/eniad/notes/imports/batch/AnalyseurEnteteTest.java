package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.PvTestData;
import com.eniad.notes.imports.batch.AnalyseurEntete.ResultatEntete;
import com.eniad.notes.imports.batch.ColonnesPv.BlocObjet;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static com.eniad.notes.imports.batch.ColonnesPv.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AnalyseurEnteteTest {

    @Nested
    class FichierExemple {

        private final String texte = DetecteurEncodage.decoder(PvTestData.exemple()).texte();
        private final ResultatEntete resultat = AnalyseurEntete.analyser(texte);

        @Test
        void litLEnTete() {
            var entete = resultat.entete();
            assertThat(entete.anneeUniversitaire()).isEqualTo("2025-2026");
            assertThat(entete.session()).isEqualTo((short) 1);
            assertThat(entete.objetElp()).isEqualTo("AIIR2005");
            assertThat(entete.numeroPv()).isEqualTo("1");
            assertThat(entete.dateEdition()).isEqualTo(LocalDate.of(2026, 6, 23));
        }

        @Test
        void situeLaLigneDesColonnesEtLaFinDuPv() {
            assertThat(resultat.ligneColonnes()).isEqualTo(11);
            assertThat(resultat.ligneFin()).isEqualTo(35);
        }

        @Test
        void reconnaitLesColonnesDegradees() {
            ColonnesPv colonnes = resultat.colonnes();
            // "Etud_Num\uFFFDr" -> etud_numero, "Etud_Pr\uFFFDnom" -> etud_prenom, "Result_R\uFFFDsultat" -> result_resultat
            assertThat(colonnes.index(ETUD_NUMERO)).isZero();
            assertThat(colonnes.index(ETUD_NOM)).isEqualTo(1);
            assertThat(colonnes.index(ETUD_PRENOM)).isEqualTo(2);
            assertThat(colonnes.index(ETUD_DEP)).isEqualTo(5);
            assertThat(colonnes.index(RESULT_NOTE)).isEqualTo(6);
            assertThat(colonnes.index(RESULT_RESULTAT)).isEqualTo(7);
            assertThat(colonnes.fixes()).hasSize(NB_COLONNES_FIXES);
            assertThat(colonnes.nombreColonnes()).isEqualTo(160);
        }

        @Test
        void deduitDixBlocsObjDeLEnTete() {
            assertThat(resultat.colonnes().blocs())
                    .extracting(BlocObjet::rang)
                    .containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
            assertThat(resultat.colonnes().blocs())
                    .allSatisfy(b -> assertThat(b.champs()).hasSize(NB_CHAMPS_OBJET));
        }

        @Test
        void lesIndexPermettentDeLireUneLigneEtudiant() {
            // Ligne 13 : premier etudiant ; bloc 5 = RECH OPER (AIIR2505), note 18.
            String[] ligne = AnalyseurEntete.cellules(texte.split("\r?\n")[12]);
            ColonnesPv colonnes = resultat.colonnes();
            BlocObjet bloc5 = colonnes.blocs().get(4);

            assertThat(ligne[colonnes.index(ETUD_NUMERO)].strip()).isEqualTo("123456");
            assertThat(ligne[colonnes.index(RESULT_NOTE)].strip()).isEqualTo("12.00");
            assertThat(ligne[bloc5.index(OBJ_CODE)]).isEqualTo("AIIR2505");
            assertThat(ligne[bloc5.index(OBJ_LIBELLE)]).isEqualTo("RECH OPER");
            assertThat(ligne[bloc5.index(OBJ_NOTE)]).isEqualTo("18");
            assertThat(ligne[bloc5.index(OBJ_RESULTAT)]).isEqualTo("V");
        }

        @Test
        void unSeulLibelleInattenduDELIBEVION() {
            assertThat(resultat.libellesInattendus()).singleElement().asString()
                    .contains("ligne 4", "PROCES-VERBAL PROVISOIRE DE DELIBEVION");
        }
    }

    @Test
    void pvCorrectSansLibelleInattendu() {
        ResultatEntete resultat = AnalyseurEntete.analyser(PvTestData.pv().texte());

        assertThat(resultat.libellesInattendus()).isEmpty();
        assertThat(resultat.colonnes().blocs()).hasSize(2);
        assertThat(resultat.entete().objetElp()).isEqualTo("AIIR2005");
    }

    @Test
    void leNombreDeBlocsVientDeLEnTete() {
        assertThat(AnalyseurEntete.analyser(PvTestData.pv().blocs(1).texte()).colonnes().blocs()).hasSize(1);
        assertThat(AnalyseurEntete.analyser(PvTestData.pv().blocs(13).texte()).colonnes().blocs()).hasSize(13);
    }

    @Test
    void lesValeursSontLuesParPositionMemeSiLeLibelleChange() {
        ResultatEntete resultat = AnalyseurEntete.analyser(PvTestData.pv()
                .annee("\t\tANNEE UNIV \t2024\t/\t2025")
                .session("\t\tSESION \t2\tADMISSION")
                .texte());

        assertThat(resultat.entete().anneeUniversitaire()).isEqualTo("2024-2025");
        assertThat(resultat.entete().session()).isEqualTo((short) 2);
        assertThat(resultat.libellesInattendus()).hasSize(2)
                .anySatisfy(m -> assertThat(m).contains("ANNEE UNIV"))
                .anySatisfy(m -> assertThat(m).contains("SESION"));
    }

    @Test
    void titreDefinitifAccepte() {
        ResultatEntete resultat = AnalyseurEntete.analyser(PvTestData.pv()
                .titre("\t\tPROCÈS-VERBAL DÉFINITIF DE DÉLIBÉRATION").texte());

        assertThat(resultat.libellesInattendus()).isEmpty();
    }

    @Test
    void colonneInconnueRetenueParSaPosition() {
        ResultatEntete resultat = AnalyseurEntete.analyser(PvTestData.pv().colonne(1, "NomEtudiant").texte());

        assertThat(resultat.colonnes().index(ETUD_NOM)).isEqualTo(1);
        assertThat(resultat.libellesInattendus()).singleElement().asString()
                .contains("NomEtudiant", "colonne 2", "etud_nom");
    }

    @Test
    void colonneDegradeeRetenueParSaPositionSansMessage() {
        // Illisible et ambigu : etud_\uFFFD pourrait etre nom, prenom, ville...
        ResultatEntete resultat = AnalyseurEntete.analyser(PvTestData.pv().colonne(4, "Etud_\uFFFD").texte());

        assertThat(resultat.colonnes().index(ETUD_VILLE)).isEqualTo(4);
        assertThat(resultat.libellesInattendus()).isEmpty();
    }

    @Test
    void erreurSansMarqueurDeDebut() {
        assertThatThrownBy(() -> AnalyseurEntete.analyser("Le \t23/06/2026\nrien\n"))
                .isInstanceOf(FormatPvException.class)
                .hasMessageContaining("XX_DEBUT_PV_XX");
    }

    @Test
    void erreurSansMarqueurDeFin() {
        assertThatThrownBy(() -> AnalyseurEntete.analyser(PvTestData.pv().sansFin().texte()))
                .isInstanceOf(FormatPvException.class)
                .hasMessageContaining("XX_FIN_PV_XX");
    }

    @Test
    void erreurSansBlocObj() {
        assertThatThrownBy(() -> AnalyseurEntete.analyser(PvTestData.pv().blocs(0).texte()))
                .isInstanceOf(FormatPvException.class)
                .hasMessageContaining("ObjN_");
    }

    @Test
    void erreurSiAnneeIncoherente() {
        assertThatThrownBy(() -> AnalyseurEntete.analyser(PvTestData.pv()
                .annee("\t\tANNEE UNIVERSITAIRE \t2025\t/\t2027").texte()))
                .isInstanceOf(FormatPvException.class)
                .hasMessageContaining("2025/2027");
    }

    @Test
    void erreurSiSessionInvalide() {
        assertThatThrownBy(() -> AnalyseurEntete.analyser(PvTestData.pv()
                .session("\t\tSESSION \t3\tADMISSION").texte()))
                .isInstanceOf(FormatPvException.class)
                .hasMessageContaining("Session invalide");
    }
}
