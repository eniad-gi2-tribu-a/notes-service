package com.eniad.notes.imports;

import com.eniad.notes.etudiant.EtudiantConnu;
import com.eniad.notes.etudiant.EtudiantConnuRepository;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.Gravite;
import com.eniad.notes.imports.domain.StatutImport;
import com.eniad.notes.imports.dto.ImportRapport;
import com.eniad.notes.imports.dto.ImportRapport.Anomalie;
import com.eniad.notes.imports.dto.PageLignesImport;
import com.eniad.notes.imports.repository.ImportPvRepository;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.domain.SourcePv;
import com.eniad.notes.pv.domain.StatutPv;
import com.eniad.notes.pv.dto.PvResume;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Critere d'acceptation F17 (section 9) : l'import de PV.TXT produit exactement le rapport
 * de la section 3, avec PostgreSQL (Testcontainers), les migrations Flyway et le schema
 * verifie par Hibernate. L'etudiant 123456 est present dans EtudiantConnu.
 *
 * <p>Ignore si Docker n'est pas disponible.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@AutoConfigureMockMvc
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class ImportPvIntegrationTest {

    /** Une anomalie du rapport, sans id ni message. */
    record Attendue(CodeAnomalie code, Gravite gravite, Integer ligneFichier, boolean resolue) {

        static Attendue of(Anomalie a) {
            return new Attendue(a.code(), a.gravite(), a.ligneFichier(), a.resolue());
        }
    }

    @Autowired
    MockMvc mvc;

    @Autowired
    JsonMapper json;

    @Autowired
    EtudiantConnuRepository etudiants;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    ImportPvRepository imports;

    @Autowired
    ProcesVerbalRepository pvs;

    @Autowired
    TransactionTemplate transaction;

    /** Etudiants admis : 123456 (cahier des charges) et 123457 a 123477 pour les rattachements. */
    @BeforeEach
    void setUp() {
        jdbc.execute("TRUNCATE proces_verbal, import_pv, etudiant_connu CASCADE");
        for (int n = 123456; n <= 123477; n++) {
            etudiants.save(new EtudiantConnu(String.valueOf(n), "Nom" + n, "Prenom" + n));
        }
    }

    @Test
    void pvTxtProduitExactementLeRapportDeLaSection3() throws Exception {
        ImportRapport depot = deposer();
        ImportRapport rapport = lire(depot.id());

        // Le rapport relu en base est celui renvoye au depot.
        assertThat(rapport).usingRecursiveComparison().ignoringCollectionOrder().isEqualTo(depot);

        assertThat(rapport.statut()).isEqualTo(StatutImport.EN_CONTROLE);
        assertThat(rapport.nomFichier()).isEqualTo("PV.TXT");
        assertThat(rapport.auteur()).isEqualTo("scolarite1");
        assertThat(rapport.encodageDetecte()).isEqualTo("UTF-8");
        assertThat(rapport.sha256()).hasSize(64);
        assertThat(rapport.entete()).isEqualTo(new ImportRapport.Entete(
                "2025-2026", 1, "AIIR2005", "1", LocalDate.of(2026, 6, 23)));
        assertThat(rapport.nombreLignes()).isEqualTo(22);

        // Section 3, « Résultat attendu sur PV.TXT » : ces anomalies et aucune autre.
        List<Attendue> attendues = new ArrayList<>(List.of(
                // BLOQUANT : NUMERO_DUPLIQUE, 22 lignes au numero 123456
                new Attendue(CodeAnomalie.NUMERO_DUPLIQUE, Gravite.BLOQUANT, 13, false),
                // A_VERIFIER : ELIMINATOIRE_VALIDE ligne 24, MOYENNE_INCOHERENTE, ENTETE_INATTENDU
                new Attendue(CodeAnomalie.ELIMINATOIRE_VALIDE, Gravite.A_VERIFIER, 24, false),
                new Attendue(CodeAnomalie.MOYENNE_INCOHERENTE, Gravite.A_VERIFIER, null, false),
                new Attendue(CodeAnomalie.ENTETE_INATTENDU, Gravite.A_VERIFIER, null, false),
                // CORRIGE : ENCODAGE_DEGRADE (49 caracteres), ESPACES_SUPERFLUS (22 lignes)
                new Attendue(CodeAnomalie.ENCODAGE_DEGRADE, Gravite.CORRIGE, null, true)));
        IntStream.rangeClosed(13, 34).forEach(ligne ->
                attendues.add(new Attendue(CodeAnomalie.ESPACES_SUPERFLUS, Gravite.CORRIGE, ligne, true)));

        assertThat(rapport.anomalies()).extracting(Attendue::of).containsExactlyInAnyOrderElementsOf(attendues);

        assertThat(message(rapport, CodeAnomalie.NUMERO_DUPLIQUE)).startsWith("Le numéro 123456 apparaît sur 22 lignes");
        assertThat(message(rapport, CodeAnomalie.ELIMINATOIRE_VALIDE)).contains("RECH OPER", "3/20");
        assertThat(message(rapport, CodeAnomalie.MOYENNE_INCOHERENTE)).contains("(12.00) sur les 22 lignes");
        assertThat(message(rapport, CodeAnomalie.ENTETE_INATTENDU)).contains("DELIBEVION");
        assertThat(message(rapport, CodeAnomalie.ENCODAGE_DEGRADE)).startsWith("49 caractère(s) illisible(s)");

        assertThat(rapport.resume())
                .containsEntry(Gravite.BLOQUANT, 1L)
                .containsEntry(Gravite.A_VERIFIER, 3L)
                .containsEntry(Gravite.CORRIGE, 23L);
        assertThat(rapport.validable()).isFalse();

        // Les anomalies de fichier viennent en premier, puis les anomalies par ligne.
        assertThat(rapport.anomalies().subList(0, 3)).allSatisfy(a -> assertThat(a.ligneFichier()).isNull());
    }

    @Test
    void lignesLuesConsultablesParPage() throws Exception {
        long id = deposer().id();

        PageLignesImport premiere = lignes(id, 0, 5);
        assertThat(premiere.totalElements()).isEqualTo(22);
        assertThat(premiere.totalPages()).isEqualTo(5);
        assertThat(premiere.content()).hasSize(5);
        assertThat(premiere.content().get(0)).satisfies(l -> {
            assertThat(l.ligneFichier()).isEqualTo(13);
            assertThat(l.etudiantNumero()).isEqualTo("123456");
            assertThat(l.nomLu()).isEqualTo("Nom");
            assertThat(l.noteSemestreSource()).isEqualByComparingTo("12.00");
            assertThat(l.notes()).hasSize(10);
        });

        // Ligne 24 : 12e ligne, 3e page de 5 ; RECH OPER (bloc 5) a 3/20.
        PageLignesImport troisieme = lignes(id, 2, 5);
        assertThat(troisieme.content().get(1)).satisfies(l -> {
            assertThat(l.ligneFichier()).isEqualTo(24);
            assertThat(l.notes().get(4).elementCode()).isEqualTo("AIIR2505");
            assertThat(l.notes().get(4).valeur()).isEqualByComparingTo("3");
        });

        assertThat(lignes(id, 4, 5).content()).extracting(l -> l.ligneFichier()).containsExactly(33, 34);
    }

    @Test
    void memeFichierDeuxFoisDeclenchePvDejaImporte() throws Exception {
        deposer();
        ImportRapport second = deposer();

        assertThat(second.anomalies()).anySatisfy(a -> {
            assertThat(a.code()).isEqualTo(CodeAnomalie.PV_DEJA_IMPORTE);
            assertThat(a.gravite()).isEqualTo(Gravite.BLOQUANT);
        });
    }

    @Test
    void importInconnuRenvoie404() throws Exception {
        mvc.perform(get("/api/imports/999999").with(scolarite())).andExpect(status().isNotFound());
        mvc.perform(get("/api/imports/999999/lignes").with(scolarite())).andExpect(status().isNotFound());
    }

    @Test
    void validationRefuseeTantQueNumeroDupliqueNEstPasResolueEtRienNEstEcrit() throws Exception {
        long id = deposer().id();

        mvc.perform(post("/api/imports/{id}/validation", id).with(scolarite()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IMPORT_BLOQUE"))
                .andExpect(jsonPath("$.detail").value("Il reste 1 anomalie(s) BLOQUANT non résolue(s)"));

        assertThat(pvs.count()).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM ligne_pv", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM note", Integer.class)).isZero();
        assertThat(imports.findById(id)).get().extracting(i -> i.getStatut()).isEqualTo(StatutImport.EN_CONTROLE);
    }

    @Test
    void rattacherPuisValiderCreeLePvEnUneTransaction() throws Exception {
        long id = deposer().id();

        // La ligne 13 garde 123456 ; les lignes 14 a 34 sont rattachees a 123457 ... 123477.
        StringBuilder corps = new StringBuilder("{\"rattachements\": [");
        for (int ligne = 14; ligne <= 34; ligne++) {
            corps.append(ligne > 14 ? "," : "")
                    .append("{\"ligneFichier\": %d, \"etudiantNumero\": \"%d\"}".formatted(ligne, 123443 + ligne));
        }
        corps.append("]}");
        String reponse = mvc.perform(post("/api/imports/{id}/rattachements", id).with(scolarite())
                        .contentType(MediaType.APPLICATION_JSON).content(corps.toString()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        ImportRapport rattache = json.readValue(reponse, ImportRapport.class);
        assertThat(rattache.anomalies()).noneMatch(a -> a.code() == CodeAnomalie.NUMERO_DUPLIQUE);
        assertThat(rattache.resume()).containsEntry(Gravite.BLOQUANT, 0L);
        assertThat(rattache.validable()).isTrue();

        String pvJson = mvc.perform(post("/api/imports/{id}/validation", id).with(scolarite()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        PvResume resume = json.readValue(pvJson, PvResume.class);
        assertThat(resume.statut()).isEqualTo(StatutPv.IMPORTE);
        assertThat(resume.source()).isEqualTo(SourcePv.DIGIT_ROUND);
        assertThat(resume.objetElp()).isEqualTo("AIIR2005");
        assertThat(resume.anneeUniversitaire()).isEqualTo("2025-2026");
        assertThat(resume.session()).isEqualTo(1);
        assertThat(resume.numeroPv()).isEqualTo("1");
        assertThat(resume.dateEdition()).isEqualTo(LocalDate.of(2026, 6, 23));

        assertThat(imports.findById(id)).get().extracting(i -> i.getStatut()).isEqualTo(StatutImport.VALIDE);
        transaction.executeWithoutResult(t -> {
            ProcesVerbal pv = pvs.findById(resume.id()).orElseThrow();
            assertThat(pv.getImportId()).isEqualTo(id);
            assertThat(pv.getLignes()).hasSize(22);
            assertThat(pv.getLignes().get(0).getEtudiantNumero()).isEqualTo("123456");
            assertThat(pv.getLignes().get(11)).satisfies(l -> {
                assertThat(l.getLigneFichier()).isEqualTo(24);
                assertThat(l.getEtudiantNumero()).isEqualTo("123467");
                assertThat(l.getNotes()).hasSize(10);
                assertThat(l.getNotes()).filteredOn(n -> n.getElementCode().equals("AIIR2505")).singleElement()
                        .satisfies(n -> assertThat(n.getValeur()).isEqualByComparingTo("3"));
            });
        });
        assertThat(jdbc.queryForObject("SELECT count(*) FROM note", Integer.class)).isEqualTo(220);

        // L'import valide ne peut plus etre valide, rattache ni annule.
        mvc.perform(post("/api/imports/{id}/validation", id).with(scolarite()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IMPORT_NON_MODIFIABLE"));
        mvc.perform(delete("/api/imports/{id}", id).with(scolarite()))
                .andExpect(status().isConflict());

        // Le meme fichier redepose : meme empreinte et PV existant.
        ImportRapport redepot = deposer();
        assertThat(redepot.anomalies()).filteredOn(a -> a.code() == CodeAnomalie.PV_DEJA_IMPORTE).hasSize(2);
    }

    @Test
    void rattachementDUneLigneAbsenteRefuseEn400() throws Exception {
        long id = deposer().id();

        mvc.perform(post("/api/imports/{id}/rattachements", id).with(scolarite())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rattachements\": [{\"ligneFichier\": 99, \"etudiantNumero\": \"123457\"}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("RATTACHEMENT_INVALIDE"));
    }

    @Test
    void annulerPuisRedeposerLeMemeFichier() throws Exception {
        long id = deposer().id();

        mvc.perform(delete("/api/imports/{id}", id).with(scolarite())).andExpect(status().isNoContent());

        assertThat(lire(id).statut()).isEqualTo(StatutImport.ANNULE);
        mvc.perform(post("/api/imports/{id}/validation", id).with(scolarite()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IMPORT_NON_MODIFIABLE"));
        mvc.perform(delete("/api/imports/{id}", id).with(scolarite())).andExpect(status().isConflict());

        // Un import annule ne compte plus : pas de PV_DEJA_IMPORTE au redepot.
        assertThat(deposer().anomalies()).noneMatch(a -> a.code() == CodeAnomalie.PV_DEJA_IMPORTE);
    }

    @Test
    void annulerLAutreDepotLeveLeDoublonALaValidation() throws Exception {
        long premier = deposer().id();
        ImportRapport second = deposer();
        assertThat(second.anomalies()).anyMatch(a -> a.code() == CodeAnomalie.PV_DEJA_IMPORTE);

        mvc.perform(delete("/api/imports/{id}", premier).with(scolarite())).andExpect(status().isNoContent());
        mvc.perform(post("/api/imports/{id}/validation", second.id()).with(scolarite()))
                .andExpect(status().isConflict());

        // PV_DEJA_IMPORTE a ete relance et n'est plus la ; seul NUMERO_DUPLIQUE bloque encore.
        assertThat(lire(second.id()).anomalies())
                .filteredOn(a -> a.gravite() == Gravite.BLOQUANT)
                .extracting(Anomalie::code)
                .containsExactly(CodeAnomalie.NUMERO_DUPLIQUE);
    }

    private ImportRapport deposer() throws Exception {
        var fichier = new MockMultipartFile("fichier", "PV.TXT", "text/plain", PvTestData.exemple());
        String corps = mvc.perform(multipart("/api/imports/pv").file(fichier).with(scolarite()))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return json.readValue(corps, ImportRapport.class);
    }

    private ImportRapport lire(long id) throws Exception {
        String corps = mvc.perform(get("/api/imports/{id}", id).with(scolarite()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readValue(corps, ImportRapport.class);
    }

    private PageLignesImport lignes(long id, int page, int size) throws Exception {
        String corps = mvc.perform(get("/api/imports/{id}/lignes", id)
                        .param("page", String.valueOf(page)).param("size", String.valueOf(size))
                        .with(scolarite()))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readValue(corps, PageLignesImport.class);
    }

    private static String message(ImportRapport rapport, CodeAnomalie code) {
        return rapport.anomalies().stream().filter(a -> a.code() == code).findFirst().orElseThrow().message();
    }

    private static RequestPostProcessor scolarite() {
        return jwt().jwt(j -> j.claim("preferred_username", "scolarite1"))
                .authorities(new SimpleGrantedAuthority("ROLE_SCOLARITE"));
    }
}
