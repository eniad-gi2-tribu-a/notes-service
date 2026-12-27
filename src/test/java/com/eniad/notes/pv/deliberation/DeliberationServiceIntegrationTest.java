
package com.eniad.notes.pv.deliberation;

import com.eniad.notes.imports.PostgresTestConfiguration;
import com.eniad.notes.pv.service.DeliberationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class DeliberationServiceIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private DeliberationService deliberationService;

    // ==========================================
    // TEST 1 : MODULE VALIDE
    // ==========================================

    @Test
    void delibererUnEtudiantAvecUnModuleValide() {

        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{"AIIR2105"},
                new double[]{15}
        );

        deliberationService.deliberer(pvId);

        verifierStatutPv(pvId, "DELIBERE");
        verifierMoyenne(pvId, "15.00");

        verifierDecisionModule(
                pvId,
                "AIIR2105",
                "VALIDE"
        );

        verifierDecisionGlobale(pvId, "VALIDE");
    }

    // ==========================================
    // TEST 2 : MODULE COMPENSE
    // ==========================================

    @Test
    void delibererUnEtudiantAvecUnModuleCompense() {

        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{
                        "AIIR2105",
                        "AIIR2205",
                        "AIIR2305"
                },
                new double[]{8, 12, 13}
        );

        deliberationService.deliberer(pvId);

        verifierDecisionModule(
                pvId,
                "AIIR2105",
                "COMPENSE"
        );
    }

    // ==========================================
    // TEST 3 : MODULE NON VALIDE
    // ==========================================

    @Test
    void delibererUnEtudiantAvecUnModuleNonValide() {

        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{
                        "AIIR2105",
                        "AIIR2205",
                        "AIIR2305"
                },
                new double[]{8, 9, 9}
        );

        deliberationService.deliberer(pvId);

        verifierDecisionModule(
                pvId,
                "AIIR2105",
                "NON_VALIDE"
        );
    }

    // ==========================================
    // TEST 4 : NOTE ELIMINATOIRE
    // ==========================================

    @Test
    void delibererUnEtudiantAvecUneNoteEliminatoire() {

        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{
                        "AIIR2105",
                        "AIIR2205",
                        "AIIR2305"
                },
                new double[]{4, 15, 16}
        );

        deliberationService.deliberer(pvId);

        verifierDecisionModule(
                pvId,
                "AIIR2105",
                "ELIMINATOIRE"
        );

        verifierDecisionGlobale(pvId, "ELIMINATOIRE");
    }

    // ==========================================
    // TEST 5 : ANOMALIE ELIMINATOIRE_VALIDE
    // ==========================================

    @Test
    void detecterAnomalieEliminatoireValide() {

        // 1. Creer un PV avec une note eliminatoire de 4/20.
        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{"AIIR2105"},
                new double[]{4}
        );

        // 2. Recuperer l'identifiant de la ligne.
        Long ligneId = jdbc.queryForObject(
                "SELECT id FROM ligne_pv WHERE pv_id = ?",
                Long.class,
                pvId
        );

        // 3. Simuler Digit Round : la note est declaree VALIDE.
        jdbc.update("""
                UPDATE note
                SET resultat_source = ?
                WHERE ligne_id = ?
                  AND element_code = ?
                """,
                "V",
                ligneId,
                "AIIR2105"
        );

        // 4. Lancer la deliberation P3.
        deliberationService.deliberer(pvId);

        // 5. Verifier que le module est ELIMINATOIRE.
        verifierDecisionModule(
                pvId,
                "AIIR2105",
                "ELIMINATOIRE"
        );

        // 6. Verifier qu'une anomalie a ete enregistree.
        Integer nombreAnomalies = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM anomalie_deliberation
                WHERE pv_id = ?
                  AND code = ?
                """,
                Integer.class,
                pvId,
                "ELIMINATOIRE_VALIDE"
        );

        assertThat(nombreAnomalies).isEqualTo(1);

        // 7. Verifier le message de l'anomalie.
        String message = jdbc.queryForObject("""
                SELECT message
                FROM anomalie_deliberation
                WHERE pv_id = ?
                  AND code = ?
                """,
                String.class,
                pvId,
                "ELIMINATOIRE_VALIDE"
        );

        assertThat(message)
                .contains("AIIR2105")
                .contains("ELIMINATOIRE")
                .contains("4.0");
    }

    // ==========================================
    // TEST 6 : PV VERROUILLE
    // ==========================================

    @Test
    void refuserDeliberationPvVerrouille() {

        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{"AIIR2105"},
                new double[]{15}
        );

        // Verrouiller le PV.
        jdbc.update("""
                UPDATE proces_verbal
                SET verrouille = true
                WHERE id = ?
                """, pvId);

        // La deliberation doit etre refusee.
        assertThatThrownBy(() -> deliberationService.deliberer(pvId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("verrouille");

        // Le PV doit conserver son statut initial.
        verifierStatutPv(pvId, "IMPORTE");
    }

    // ==========================================
    // TEST 7 : PV PUBLIE
    // ==========================================

    @Test
    void refuserDeliberationPvPublie() {

        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{"AIIR2105"},
                new double[]{15}
        );

        // Passer le PV au statut PUBLIE.
        jdbc.update("""
                UPDATE proces_verbal
                SET statut = ?
                WHERE id = ?
                """, "PUBLIE", pvId);

        // La deliberation doit etre refusee.
        assertThatThrownBy(() -> deliberationService.deliberer(pvId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("publie");

        // Le statut ne doit pas changer.
        verifierStatutPv(pvId, "PUBLIE");
    }

    // ==========================================
    // TEST 8 : PV DEFINITIF
    // ==========================================

    @Test
    void refuserDeliberationPvDefinitif() {

        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{"AIIR2105"},
                new double[]{15}
        );

        // Passer le PV au statut DEFINITIF.
        jdbc.update("""
                UPDATE proces_verbal
                SET statut = ?
                WHERE id = ?
                """, "DEFINITIF", pvId);

        // La deliberation doit etre refusee.
        assertThatThrownBy(() -> deliberationService.deliberer(pvId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("publie ou definitif");

        // Le statut ne doit pas changer.
        verifierStatutPv(pvId, "DEFINITIF");
    }

    // ==========================================
    // CREATION D'UN PV ET D'UN ETUDIANT
    // ==========================================

    private Long creerPvAvecPlusieursNotes(
            String[] modules,
            double[] valeurs) {

        if (modules.length != valeurs.length) {
            throw new IllegalArgumentException(
                    "Le nombre de modules doit correspondre au nombre de notes."
            );
        }

        String suffixe = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        Long pvId = jdbc.queryForObject("""
                INSERT INTO proces_verbal (
                    annee_universitaire,
                    objet_elp,
                    session,
                    numero_pv,
                    source,
                    statut,
                    verrouille,
                    import_id
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, NULL)
                RETURNING id
                """,
                Long.class,
                "2026-2027",
                "AIIR-S2-P3",
                1,
                "P3-" + suffixe,
                "SAISIE",
                "IMPORTE",
                false
        );

        Long ligneId = jdbc.queryForObject("""
                INSERT INTO ligne_pv (
                    pv_id,
                    ligne_fichier,
                    etudiant_numero,
                    nom_lu,
                    prenom_lu
                )
                VALUES (?, ?, ?, ?, ?)
                RETURNING id
                """,
                Long.class,
                pvId,
                1,
                "T" + suffixe,
                "Test",
                "Etudiant"
        );

        for (int i = 0; i < modules.length; i++) {

            jdbc.update("""
                    INSERT INTO note (
                        ligne_id,
                        element_code,
                        valeur
                    )
                    VALUES (?, ?, ?)
                    """,
                    ligneId,
                    modules[i],
                    valeurs[i]
            );
        }

        return pvId;
    }

    // ==========================================
    // VERIFICATION DU STATUT DU PV
    // ==========================================

    private void verifierStatutPv(
            Long pvId,
            String statutAttendu) {

        String statut = jdbc.queryForObject("""
                SELECT statut
                FROM proces_verbal
                WHERE id = ?
                """,
                String.class,
                pvId
        );

        assertThat(statut).isEqualTo(statutAttendu);
    }

    // ==========================================
    // VERIFICATION DE LA MOYENNE
    // ==========================================

    private void verifierMoyenne(
            Long pvId,
            String moyenneAttendue) {

        BigDecimal moyenne = jdbc.queryForObject("""
                SELECT moyenne_recalculee
                FROM ligne_pv
                WHERE pv_id = ?
                """,
                BigDecimal.class,
                pvId
        );

        assertThat(moyenne)
                .isEqualByComparingTo(moyenneAttendue);
    }

    // ==========================================
    // VERIFICATION DE LA DECISION DU MODULE
    // ==========================================

    private void verifierDecisionModule(
            Long pvId,
            String moduleCode,
            String decisionAttendue) {

        String decision = jdbc.queryForObject("""
                SELECT rm.decision
                FROM resultat_module rm
                JOIN ligne_pv lp ON lp.id = rm.ligne_id
                WHERE lp.pv_id = ?
                  AND rm.module_code = ?
                """,
                String.class,
                pvId,
                moduleCode
        );

        assertThat(decision).isEqualTo(decisionAttendue);
    }

    // ==========================================
    // VERIFICATION DE LA DECISION GLOBALE
    // ==========================================

    private void verifierDecisionGlobale(
            Long pvId,
            String decisionAttendue) {

        String decision = jdbc.queryForObject("""
                SELECT resultat_calcule
                FROM ligne_pv
                WHERE pv_id = ?
                """,
                String.class,
                pvId
        );

        assertThat(decision).isEqualTo(decisionAttendue);
    }

    // ==========================================
    // TEST 9 : REDELIBERATION APRES MODIFICATION
    // ==========================================

    @Test
    void reDelibererUnPvApresModificationDuneNote() {

        // 1. Creer un PV avec une note de 15/20.
        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{"AIIR2105"},
                new double[]{15}
        );

        // 2. Premiere deliberation.
        deliberationService.deliberer(pvId);

        // 3. Recuperer l'identifiant de la ligne.
        Long ligneId = jdbc.queryForObject(
                "SELECT id FROM ligne_pv WHERE pv_id = ?",
                Long.class,
                pvId
        );

        // 4. Verifier la premiere decision.
        verifierDecisionModule(
                pvId,
                "AIIR2105",
                "VALIDE"
        );

        // 5. Modifier la note : 15 devient 4.
        jdbc.update("""
                UPDATE note
                SET valeur = ?
                WHERE ligne_id = ?
                  AND element_code = ?
                """,
                4.00,
                ligneId,
                "AIIR2105"
        );

        // Signaler au PV qu'une note a ete modifiee.
        jdbc.update("""
                UPDATE proces_verbal
                SET revision_notes = revision_notes + 1
                WHERE id = ?
                """,
                pvId
        );

        // 6. Relancer la deliberation.
        deliberationService.deliberer(pvId);

        // 7. Verifier la nouvelle decision.
        verifierDecisionModule(
                pvId,
                "AIIR2105",
                "ELIMINATOIRE"
        );

        // 8. Verifier la decision globale.
        verifierDecisionGlobale(
                pvId,
                "ELIMINATOIRE"
        );

        // 9. Verifier la nouvelle moyenne.
        verifierMoyenne(pvId, "4.00");

        // 10. Verifier qu'il n'existe aucun doublon.
        Integer nombreResultats = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM resultat_module
                WHERE ligne_id = ?
                  AND module_code = ?
                """,
                Integer.class,
                ligneId,
                "AIIR2105"
        );

        assertThat(nombreResultats).isEqualTo(1);
    }

    // ==========================================
    // TEST 10 : ANOMALIE MOYENNE SEMESTRIELLE
    // ==========================================

    @Test
    void detecterAnomalieMoyenneSemestreIncoherente() {

        // 1. Creer un PV avec une note de 15/20.
        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{"AIIR2105"},
                new double[]{15}
        );

        // 2. Recuperer l'identifiant de la ligne.
        Long ligneId = jdbc.queryForObject(
                "SELECT id FROM ligne_pv WHERE pv_id = ?",
                Long.class,
                pvId
        );

        // 3. Simuler la moyenne importee depuis Digit Round : 12/20.
        jdbc.update("""
                UPDATE ligne_pv
                SET note_semestre_source = ?
                WHERE id = ?
                """,
                new BigDecimal("12.00"),
                ligneId
        );

        // 4. Lancer la deliberation P3.
        deliberationService.deliberer(pvId);

        // 5. Verifier que P3 recalcule la moyenne a 15/20.
        verifierMoyenne(pvId, "15.00");

        // 6. Verifier la presence de l'anomalie.
        Integer nombreAnomalies = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM anomalie_deliberation
                WHERE pv_id = ?
                  AND code = ?
                """,
                Integer.class,
                pvId,
                "MOYENNE_SEMESTRE_INCOHERENTE"
        );

        assertThat(nombreAnomalies).isEqualTo(1);

        // 7. Verifier le message.
        String message = jdbc.queryForObject("""
                SELECT message
                FROM anomalie_deliberation
                WHERE pv_id = ?
                  AND code = ?
                """,
                String.class,
                pvId,
                "MOYENNE_SEMESTRE_INCOHERENTE"
        );

        assertThat(message)
                .contains("12.00")
                .contains("15.00");
    }

    // ==========================================
    // TEST 11 : RESULTAT SEMESTRIEL COHERENT
    // ==========================================

    @Test
    void nePasDetecterAnomalieResultatSemestreCoherent() {

        // 1. Creer un PV avec une note permettant une decision VALIDE.
        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{"AIIR2105"},
                new double[]{15}
        );

        Long ligneId = jdbc.queryForObject(
                "SELECT id FROM ligne_pv WHERE pv_id = ?",
                Long.class,
                pvId
        );

        // 2. Simuler le resultat source Digit Round.
        jdbc.update("""
                UPDATE ligne_pv
                SET resultat_source = ?
                WHERE id = ?
                """,
                "V",
                ligneId
        );

        // 3. Deliberer.
        deliberationService.deliberer(pvId);

        // 4. P3 doit calculer VALIDE.
        verifierDecisionGlobale(pvId, "VALIDE");

        // 5. Aucune anomalie de resultat ne doit etre creee.
        Integer nombreAnomalies = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM anomalie_deliberation
                WHERE pv_id = ?
                  AND code = ?
                """,
                Integer.class,
                pvId,
                "RESULTAT_SEMESTRE_INCOHERENT"
        );

        assertThat(nombreAnomalies).isZero();
    }

    // ==========================================
    // TEST 12 : RESULTAT SEMESTRIEL INCOHERENT
    // ==========================================

    @Test
    void detecterAnomalieResultatSemestreIncoherent() {

        // 1. Creer un PV avec une note eliminatoire.
        Long pvId = creerPvAvecPlusieursNotes(
                new String[]{"AIIR2105"},
                new double[]{4}
        );

        Long ligneId = jdbc.queryForObject(
                "SELECT id FROM ligne_pv WHERE pv_id = ?",
                Long.class,
                pvId
        );

        // 2. Simuler Digit Round : resultat source V.
        jdbc.update("""
                UPDATE ligne_pv
                SET resultat_source = ?
                WHERE id = ?
                """,
                "V",
                ligneId
        );

        // 3. Deliberer.
        deliberationService.deliberer(pvId);

        // 4. P3 doit calculer ELIMINATOIRE.
        verifierDecisionGlobale(pvId, "ELIMINATOIRE");

        // 5. Verifier la presence de l'anomalie.
        Integer nombreAnomalies = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM anomalie_deliberation
                WHERE pv_id = ?
                  AND code = ?
                """,
                Integer.class,
                pvId,
                "RESULTAT_SEMESTRE_INCOHERENT"
        );

        assertThat(nombreAnomalies).isEqualTo(1);

        // 6. Verifier le message.
        String message = jdbc.queryForObject("""
                SELECT message
                FROM anomalie_deliberation
                WHERE pv_id = ?
                  AND code = ?
                """,
                String.class,
                pvId,
                "RESULTAT_SEMESTRE_INCOHERENT"
        );

        assertThat(message)
                .contains("V")
                .contains("ELIMINATOIRE");
    }
}
