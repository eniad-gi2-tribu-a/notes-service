
package com.eniad.notes.note.web;

import com.eniad.notes.imports.PostgresTestConfiguration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class NoteWorkflowHttpIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    private static org.springframework.test.web.servlet.request.RequestPostProcessor scolarite() {
        return jwt()
                .jwt(j -> j.claim("preferred_username", "test-scolarite"))
                .authorities(new SimpleGrantedAuthority("ROLE_SCOLARITE"));
    }

    @Test
    void parcoursCompletDeliberationModificationHistoriqueEtRedeliberation()
            throws Exception {

        // 1. Créer un PV avec une note initiale de 15/20.
        Long pvId = creerPvAvecUneNote(15);
        Long noteId = recupererNoteId(pvId);

        // 2. Première délibération par HTTP.
        mvc.perform(post("/api/pv/{id}/deliberation", pvId)
                        .with(scolarite()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pvId").value(pvId))
                .andExpect(jsonPath("$.statut").value("DELIBERE"));

        verifierDecision(pvId, "VALIDE");

        // 3. Modifier la note de 15 à 4 par HTTP.
        String demande = """
                {
                    "pvId": %d,
                    "nouvelleNote": 4.00,
                    "origine": "RECLAMATION",
                    "reclamationId": 1001,
                    "auteur": "test-scolarite",
                    "motif": "Correction apres reclamation"
                }
                """.formatted(pvId);

        mvc.perform(put("/api/notes/{noteId}", noteId)
                        .with(scolarite())
                        .contentType("application/json")
                        .content(demande))
                .andExpect(status().isNoContent());

        // 4. Vérifier la nouvelle note dans PostgreSQL.
        BigDecimal nouvelleNote = jdbc.queryForObject(
                "SELECT valeur FROM note WHERE id = ?",
                BigDecimal.class,
                noteId
        );

        assertThat(nouvelleNote).isEqualByComparingTo("4.00");

        // 5. Consulter l'historique par HTTP.
        mvc.perform(get("/api/notes/{noteId}/historique", noteId)
                        .with(scolarite()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].ancienneValeur").value(15.00))
                .andExpect(jsonPath("$[0].nouvelleValeur").value(4.00))
                .andExpect(jsonPath("$[0].motif")
                        .value("Correction apres reclamation"))
                .andExpect(jsonPath("$[0].modifiePar")
                        .value("test-scolarite"));

        // 6. Vérifier la révision.
        assertThat(recupererRevision(pvId)).isEqualTo(1L);

        // 7. Relancer la délibération par HTTP.
        mvc.perform(post("/api/pv/{id}/deliberation", pvId)
                        .with(scolarite()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("DELIBERE"));

        // 8. Vérifier le nouveau résultat.
        verifierDecision(pvId, "ELIMINATOIRE");

        BigDecimal moyenne = jdbc.queryForObject("""
                SELECT moyenne_recalculee
                FROM ligne_pv
                WHERE pv_id = ?
                """,
                BigDecimal.class,
                pvId
        );

        assertThat(moyenne).isEqualByComparingTo("4.00");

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
}
