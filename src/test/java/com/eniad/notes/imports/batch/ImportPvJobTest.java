package com.eniad.notes.imports.batch;

import com.eniad.notes.etudiant.EtudiantConnu;
import com.eniad.notes.etudiant.EtudiantConnuRepository;
import com.eniad.notes.imports.PostgresTestConfiguration;
import com.eniad.notes.imports.PvTestData;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.FichierImport;
import com.eniad.notes.imports.domain.Gravite;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.dto.ImportRapport;
import com.eniad.notes.imports.repository.FichierImportRepository;
import com.eniad.notes.imports.repository.ImportPvRepository;
import com.eniad.notes.imports.repository.LigneImportRepository;
import com.eniad.notes.imports.service.ImportService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * importPvJob sur PostgreSQL : encodage, en-tete, lignes, controles. L'import et son fichier
 * sont enregistres comme au depot, puis le job est lance. Ignore si Docker n'est pas disponible.
 */
@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=validate")
@Import(PostgresTestConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class ImportPvJobTest {

    @Autowired ImportPvJobLauncher jobLauncher;
    @Autowired ImportPvRepository imports;
    @Autowired FichierImportRepository fichiers;
    @Autowired LigneImportRepository lignes;
    @Autowired EtudiantConnuRepository etudiants;
    @Autowired ImportService importService;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transaction;

    @BeforeEach
    void setUp() {
        jdbc.execute("TRUNCATE proces_verbal, import_pv, etudiant_connu CASCADE");
        etudiants.save(new EtudiantConnu("123456", "Nom", "Prenom"));
    }

    @Test
    void renseigneLEncodageEtLEnTeteSansAnomaliePourUnPvPropre() {
        long id = enregistrer(PvTestData.pv().texte().getBytes(StandardCharsets.UTF_8));

        jobLauncher.lancer(id);

        ImportPv importPv = imports.findById(id).orElseThrow();
        assertThat(importPv.getEncodageDetecte()).isEqualTo("UTF-8");
        assertThat(importPv.getObjetElp()).isEqualTo("AIIR2005");
        assertThat(importPv.getAnneeUniversitaire()).isEqualTo("2025-2026");
        assertThat(importService.rapport(id).anomalies()).isEmpty();
    }

    @Test
    void fichierExempleProduitLeRapportAttenduDuCahierDesCharges() {
        long id = enregistrer(PvTestData.exemple());

        jobLauncher.lancer(id);

        ImportRapport rapport = importService.rapport(id);
        assertThat(rapport.encodageDetecte()).isEqualTo("UTF-8");
        assertThat(rapport.entete()).isEqualTo(new ImportRapport.Entete(
                "2025-2026", 1, "AIIR2005", "1", LocalDate.of(2026, 6, 23)));
        assertThat(anomalies(rapport, Gravite.BLOQUANT)).singleElement().satisfies(a -> {
            assertThat(a.code()).isEqualTo(CodeAnomalie.NUMERO_DUPLIQUE);
            assertThat(a.message()).startsWith("Le numéro 123456 apparaît sur 22 lignes");
        });
        List<ImportRapport.Anomalie> aVerifier = anomalies(rapport, Gravite.A_VERIFIER);
        assertThat(aVerifier).extracting(ImportRapport.Anomalie::code).containsExactlyInAnyOrder(
                CodeAnomalie.ELIMINATOIRE_VALIDE, CodeAnomalie.MOYENNE_INCOHERENTE, CodeAnomalie.ENTETE_INATTENDU);
        assertThat(aVerifier).anySatisfy(a -> {
            assertThat(a.code()).isEqualTo(CodeAnomalie.ELIMINATOIRE_VALIDE);
            assertThat(a.ligneFichier()).isEqualTo(24);
            assertThat(a.message()).contains("RECH OPER", "3/20");
        });
        assertThat(aVerifier).anySatisfy(a -> {
            assertThat(a.code()).isEqualTo(CodeAnomalie.MOYENNE_INCOHERENTE);
            assertThat(a.ligneFichier()).isNull();
            assertThat(a.message()).contains("(12.00) sur les 22 lignes");
        });
        assertThat(aVerifier).anySatisfy(a -> assertThat(a.message()).contains("DELIBEVION"));
        List<ImportRapport.Anomalie> corrigees = anomalies(rapport, Gravite.CORRIGE);
        assertThat(corrigees).filteredOn(a -> a.code() == CodeAnomalie.ENCODAGE_DEGRADE).singleElement()
                .satisfies(a -> assertThat(a.message()).startsWith("49 caractère(s) illisible(s)"));
        assertThat(corrigees).allSatisfy(a -> assertThat(a.resolue()).isTrue());
        assertThat(rapport.resume())
                .containsEntry(Gravite.BLOQUANT, 1L)
                .containsEntry(Gravite.A_VERIFIER, 3L)
                .containsEntry(Gravite.CORRIGE, 23L);
        assertThat(rapport.validable()).isFalse();
    }

    @Test
    void fichierExempleEnregistreLes22LignesAvecLeursNotes() {
        long id = enregistrer(PvTestData.exemple());

        jobLauncher.lancer(id);

        assertThat(imports.findById(id).orElseThrow().getNombreLignes()).isEqualTo(22);
        transaction.executeWithoutResult(t -> {
            List<LigneImport> lues = lignes.findAllByImportPvIdOrderByLigneFichierAsc(id);
            assertThat(lues).hasSize(22).allSatisfy(l -> {
                assertThat(l.getEtudiantNumero()).isEqualTo("123456");
                assertThat(l.getEtudiantNumeroRattache()).isNull();
                assertThat(l.getNomLu()).isEqualTo("Nom");
                assertThat(l.getNotes()).hasSize(10);
            });
            assertThat(lues).extracting(LigneImport::getLigneFichier)
                    .containsExactlyElementsOf(IntStream.rangeClosed(13, 34).boxed().toList());
            LigneImport ligne24 = lues.get(11);
            assertThat(ligne24.getNotes().get(4).getElementCode()).isEqualTo("AIIR2505");
            assertThat(ligne24.getNotes().get(4).getValeur()).isEqualByComparingTo("3");
        });
    }

    @Test
    void fichierExempleProduitUneAnomalieEspacesSuperflusParLigne() {
        long id = enregistrer(PvTestData.exemple());

        jobLauncher.lancer(id);

        List<ImportRapport.Anomalie> espaces = importService.rapport(id).anomalies().stream()
                .filter(a -> a.code() == CodeAnomalie.ESPACES_SUPERFLUS)
                .toList();
        assertThat(espaces).hasSize(22).allSatisfy(a -> {
            assertThat(a.gravite()).isEqualTo(Gravite.CORRIGE);
            assertThat(a.resolue()).isTrue();
            assertThat(a.message()).contains("123456");
        });
        assertThat(espaces).extracting(ImportRapport.Anomalie::ligneFichier)
                .containsExactlyElementsOf(IntStream.rangeClosed(13, 34).boxed().toList());
        assertThat(espaces.get(0).message()).contains("nom, prénom, ville");
    }

    @Test
    void fichierWindows1252LisibleSansAnomalie() {
        long id = enregistrer(PvTestData.pv().texte().getBytes(Charset.forName("windows-1252")));

        jobLauncher.lancer(id);

        ImportRapport rapport = importService.rapport(id);
        assertThat(rapport.encodageDetecte()).isEqualTo("windows-1252");
        assertThat(rapport.anomalies()).isEmpty();
    }

    @Test
    void memeFichierDeposeDeuxFoisProduitPvDejaImporte() {
        byte[] contenu = PvTestData.pv().texte().getBytes(StandardCharsets.UTF_8);
        jobLauncher.lancer(enregistrer(contenu));
        long second = enregistrer(contenu);

        jobLauncher.lancer(second);

        assertThat(importService.rapport(second).anomalies()).singleElement().satisfies(a -> {
            assertThat(a.code()).isEqualTo(CodeAnomalie.PV_DEJA_IMPORTE);
            assertThat(a.gravite()).isEqualTo(Gravite.BLOQUANT);
        });
    }

    @Test
    void fichierQuiNEstPasUnPvFaitEchouerLeJobSansLigneNiAnomalie() {
        long id = enregistrer("abc".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> jobLauncher.lancer(id))
                .isInstanceOf(FormatPvException.class)
                .hasMessageContaining("XX_DEBUT_PV_XX");
        assertThat(lignes.countByImportPvId(id)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM anomalie_import WHERE import_id = ?", Integer.class, id))
                .isZero();
    }

    /** Comme ImportService.deposer avant le lancement du job. */
    private long enregistrer(byte[] contenu) {
        return transaction.execute(t -> {
            ImportPv importPv = imports.save(new ImportPv("PV.TXT", contenu.length, sha256(contenu), "scolarite1",
                    Instant.now().truncatedTo(ChronoUnit.MICROS)));
            fichiers.save(new FichierImport(importPv.getId(), contenu));
            return importPv.getId();
        });
    }

    private static String sha256(byte[] contenu) {
        try {
            return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(contenu));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static List<ImportRapport.Anomalie> anomalies(ImportRapport rapport, Gravite gravite) {
        return rapport.anomalies().stream().filter(a -> a.gravite() == gravite).toList();
    }
}
