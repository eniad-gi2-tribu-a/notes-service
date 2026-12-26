package com.eniad.notes.note.service;

import com.eniad.notes.imports.PostgresTestConfiguration;
import com.eniad.notes.note.dto.ModificationNoteRequest;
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

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class NoteServiceIntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private NoteService noteService;

    @Autowired
    private DeliberationService deliberationService;

    @Test
    void modifierUneNoteEnregistrerHistoriqueEtRedeliberer() {

        // 1. Creer un PV avec une note de 15/20.
        Long pvId = creerPvAvecUneNote(15);

        Long noteId = recupererNoteId(pvId);

        // 2. Premiere deliberation.
        deliberationService.deliberer(pvId);

        verifierDecision(pvId, "VALIDE");

        // 3. Verifier la revision initiale.
        assertThat(recupererRevision(pvId)).isZero();

        // 4. Construire la demande F15 : 15 devient 4.
        ModificationNoteRequest request = new ModificationNoteRequest();
        request.setPvId(pvId);
        request.setNouvelleNote(new BigDecimal("4.00"));
        request.setOrigine("RECLAMATION");
        request.setReclamationId(1001L);
        request.setAuteur("test-scolarite");
        request.setMotif("Correction apres reclamation");

        // 5. Utiliser le vrai service F15.
        noteService.modifierNote(noteId, request);

        // 6. Verifier la nouvelle valeur.
        BigDecimal nouvelleValeur = jdbc.queryForObject(
                "SELECT valeur FROM note WHERE id = ?",
                BigDecimal.class,
                noteId
        );

        assertThat(nouvelleValeur)
                .isEqualByComparingTo("4.00");

        // 7. La revision doit augmenter exactement une fois.
        assertThat(recupererRevision(pvId)).isEqualTo(1L);

        // 8. Verifier l'historique F15.
        Integer nombreHistoriques = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM modification_note
                WHERE note_id = ?
                """,
                Integer.class,
                noteId
        );

        assertThat(nombreHistoriques).isEqualTo(1);

        BigDecimal ancienneValeur = jdbc.queryForObject("""
                SELECT ancienne_note
                FROM modification_note
                WHERE note_id = ?
                """,
                BigDecimal.class,
                noteId
        );

        BigDecimal valeurHistorique = jdbc.queryForObject("""
                SELECT nouvelle_note
                FROM modification_note
                WHERE note_id = ?
                """,
                BigDecimal.class,
                noteId
        );

        assertThat(ancienneValeur).isEqualByComparingTo("15.00");
        assertThat(valeurHistorique).isEqualByComparingTo("4.00");

        // 9. Relancer la deliberation P3.
        deliberationService.deliberer(pvId);

        // 10. Verifier la nouvelle decision.
        verifierDecision(pvId, "ELIMINATOIRE");

        // 11. Verifier la moyenne.
        BigDecimal moyenne = jdbc.queryForObject("""
                SELECT moyenne_recalculee
                FROM ligne_pv
                WHERE pv_id = ?
                """,
                BigDecimal.class,
                pvId
        );

        assertThat(moyenne).isEqualByComparingTo("4.00");

        // 12. La revision deliberee doit etre synchronisee.
        Long revisionDeliberee = jdbc.queryForObject("""
                SELECT revision_deliberee
                FROM proces_verbal
                WHERE id = ?
                """,
                Long.class,
                pvId
        );

        assertThat(revisionDeliberee).isEqualTo(1L);
    }

    @Test
    void nePasCreerHistoriqueSiLaNoteNeChangePas() {

        Long pvId = creerPvAvecUneNote(15);
        Long noteId = recupererNoteId(pvId);

        ModificationNoteRequest request = creerDemande(pvId, "15.00");

        noteService.modifierNote(noteId, request);

        assertThat(recupererRevision(pvId)).isZero();

        Integer nombreHistoriques = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM modification_note
                WHERE note_id = ?
                """,
                Integer.class,
                noteId
        );

        assertThat(nombreHistoriques).isZero();
    }

    @Test
    void refuserModificationNotePvVerrouille() {

        Long pvId = creerPvAvecUneNote(15);
        Long noteId = recupererNoteId(pvId);

        jdbc.update("""
                UPDATE proces_verbal
                SET verrouille = true
                WHERE id = ?
                """,
                pvId
        );

        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> noteService.modifierNote(
                        noteId,
                        creerDemande(pvId, "12.00")
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("verrouille");

        assertThat(recupererRevision(pvId)).isZero();
    }

    @Test
    void refuserModificationNotePvDefinitif() {

        Long pvId = creerPvAvecUneNote(15);
        Long noteId = recupererNoteId(pvId);

        jdbc.update("""
                UPDATE proces_verbal
                SET statut = 'DEFINITIF'
                WHERE id = ?
                """,
                pvId
        );

        org.assertj.core.api.Assertions.assertThatThrownBy(
                () -> noteService.modifierNote(
                        noteId,
                        creerDemande(pvId, "12.00")
                )
        )
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("publie ou definitif");

        assertThat(recupererRevision(pvId)).isZero();
    }

    private Long creerPvAvecUneNote(double valeur) {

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
                "AIIR-S2-F15",
                1,
                "F15-" + suffixe,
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

        jdbc.update("""
                INSERT INTO note (
                    ligne_id,
                    element_code,
                    valeur
                )
                VALUES (?, ?, ?)
                """,
                ligneId,
                "AIIR2105",
                valeur
        );

        return pvId;
    }

    private Long recupererNoteId(Long pvId) {

        return jdbc.queryForObject("""
                SELECT n.id
                FROM note n
                JOIN ligne_pv lp ON lp.id = n.ligne_id
                WHERE lp.pv_id = ?
                """,
                Long.class,
                pvId
        );
    }

    private Long recupererRevision(Long pvId) {

        return jdbc.queryForObject("""
                SELECT revision_notes
                FROM proces_verbal
                WHERE id = ?
                """,
                Long.class,
                pvId
        );
    }

    private void verifierDecision(Long pvId, String decisionAttendue) {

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

    private ModificationNoteRequest creerDemande(
            Long pvId,
            String nouvelleNote) {

        ModificationNoteRequest request = new ModificationNoteRequest();

        request.setPvId(pvId);
        request.setNouvelleNote(new BigDecimal(nouvelleNote));
        request.setAuteur("test-scolarite");
        request.setMotif("Test de modification F15");

        return request;
    }
}