package com.eniad.notes.imports.service;

import com.eniad.notes.config.EniadProperties;
import com.eniad.notes.etudiant.EtudiantConnuRepository;
import com.eniad.notes.imports.batch.ImportPvJobLauncher;
import com.eniad.notes.imports.batch.LecteurLignesPv;
import com.eniad.notes.imports.controle.EtudiantInconnuControle;
import com.eniad.notes.imports.controle.NumeroDupliqueControle;
import com.eniad.notes.imports.controle.PvDejaImporteControle;
import com.eniad.notes.imports.domain.AnomalieImport;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.Gravite;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.domain.StatutImport;
import com.eniad.notes.imports.dto.ImportRapport;
import com.eniad.notes.imports.dto.RattachementRequest;
import com.eniad.notes.imports.dto.RattachementRequest.Rattachement;
import com.eniad.notes.imports.repository.AnomalieImportRepository;
import com.eniad.notes.imports.repository.FichierImportRepository;
import com.eniad.notes.imports.repository.ImportPvRepository;
import com.eniad.notes.imports.repository.LigneImportRepository;
import com.eniad.notes.imports.service.ImportException;
import com.eniad.notes.imports.service.ImportService;
import com.eniad.notes.pv.domain.LignePv;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.domain.SourcePv;
import com.eniad.notes.pv.domain.StatutPv;
import com.eniad.notes.pv.dto.PvResume;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.batch.infrastructure.support.transaction.ResourcelessTransactionManager;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Rattachement, validation et annulation d'un import. */
class ImportServiceDecisionTest {

    private static final long ID = 12L;

    private ImportPvRepository imports;
    private AnomalieImportRepository anomalieRepository;
    private LigneImportRepository ligneRepository;
    private ProcesVerbalRepository pvs;
    private ImportService service;

    private ImportPv importPv;
    private List<LigneImport> lignes;
    /** Table anomalie_import simulee. */
    private final List<AnomalieImport> anomalies = new ArrayList<>();

    @BeforeEach
    void setUp() {
        importPv = new ImportPv("PV.TXT", 100, "ab".repeat(32), "scolarite1", Instant.EPOCH);
        ReflectionTestUtils.setField(importPv, "id", ID);
        importPv.renseignerEntete("2025-2026", (short) 1, "AIIR2005", "1", LocalDate.of(2026, 6, 23));

        // Trois lignes au meme numero, comme dans PV.TXT.
        lignes = List.of(ligne(13, "123456", "18"), ligne(14, "123456", "12"), ligne(15, "123456", "3"));

        imports = mock(ImportPvRepository.class);
        when(imports.findById(ID)).thenReturn(Optional.of(importPv));
        ligneRepository = mock(LigneImportRepository.class);
        when(ligneRepository.findAllByImportPvIdOrderByLigneFichierAsc(ID)).thenReturn(lignes);
        pvs = mock(ProcesVerbalRepository.class);
        when(pvs.save(any(ProcesVerbal.class))).thenAnswer(inv -> {
            ProcesVerbal pv = inv.getArgument(0);
            ReflectionTestUtils.setField(pv, "id", 5L);
            return pv;
        });

        anomalieRepository = mock(AnomalieImportRepository.class);
        when(anomalieRepository.save(any(AnomalieImport.class))).thenAnswer(inv -> {
            AnomalieImport a = inv.getArgument(0);
            anomalies.add(a);
            return a;
        });
        when(anomalieRepository.findRapport(ID)).thenAnswer(inv -> List.copyOf(anomalies));
        when(anomalieRepository.supprimerParCodes(eq(ID), anyList())).thenAnswer(inv -> {
            List<CodeAnomalie> codes = inv.getArgument(1);
            anomalies.removeIf(a -> codes.contains(a.getCode()));
            return 0;
        });
        when(anomalieRepository.countByImportPvIdAndGraviteAndResolueFalse(eq(ID), any())).thenAnswer(inv ->
                anomalies.stream().filter(a -> a.getGravite() == inv.getArgument(1) && !a.isResolue()).count());

        // Etat apres le depot : le doublon et une correction automatique.
        anomalies.add(new AnomalieImport(importPv, 13, CodeAnomalie.NUMERO_DUPLIQUE, "Le numéro 123456 apparaît sur 3 lignes"));
        anomalies.add(new AnomalieImport(importPv, 13, CodeAnomalie.ESPACES_SUPERFLUS, "Espaces superflus"));

        EtudiantConnuRepository etudiants = mock(EtudiantConnuRepository.class);
        when(etudiants.numerosConnus(any())).thenAnswer(inv -> {
            Set<String> connus = Set.of("123456", "123457", "123458");
            return Set.copyOf(((List<String>) inv.getArgument(0)).stream().filter(connus::contains).toList());
        });
        service = new ImportService(imports, anomalieRepository, ligneRepository, pvs,
                mock(FichierImportRepository.class), mock(ImportPvJobLauncher.class),
                List.of(new EtudiantInconnuControle(etudiants), new NumeroDupliqueControle(),
                        new PvDejaImporteControle(imports, pvs)),
                new EniadProperties(), new ResourcelessTransactionManager());
    }

    private LigneImport ligne(int numero, String etudiant, String rechOper) {
        LigneImport ligne = new LigneImport(importPv, numero, etudiant, "Nom", "Prenom", "12.00",
                LecteurLignesPv.convertirNote("12.00"), "V");
        ligne.ajouterNote(1, "AIIR2105", "ADM SYS", "12", LecteurLignesPv.convertirNote("12"), "V");
        ligne.ajouterNote(5, "AIIR2505", "RECH OPER", rechOper, LecteurLignesPv.convertirNote(rechOper), "V");
        return ligne;
    }

    private static RattachementRequest rattachements(Object... ligneNumero) {
        List<Rattachement> liste = new ArrayList<>();
        for (int i = 0; i < ligneNumero.length; i += 2) {
            liste.add(new Rattachement((Integer) ligneNumero[i], (String) ligneNumero[i + 1]));
        }
        return new RattachementRequest(liste);
    }

    private static void assertImportException(Runnable action, HttpStatus status, String code) {
        assertThatThrownBy(action::run).isInstanceOfSatisfying(ImportException.class, e -> {
            assertThat(e.getStatusCode()).isEqualTo(status);
            assertThat(e.getCode()).isEqualTo(code);
        });
    }

    @Nested
    class Rattacher {

        @Test
        void leveLeDoublonEtRenvoieLeRapportMisAJour() {
            ImportRapport rapport = service.rattacher(ID, rattachements(14, "123457", 15, " 123458 "));

            assertThat(lignes).extracting(LigneImport::numeroEffectif).containsExactly("123456", "123457", "123458");
            assertThat(lignes).extracting(LigneImport::getEtudiantNumero).containsOnly("123456");
            assertThat(rapport.anomalies()).extracting(ImportRapport.Anomalie::code)
                    .containsExactly(CodeAnomalie.ESPACES_SUPERFLUS);
            assertThat(rapport.validable()).isTrue();
            verify(anomalieRepository).supprimerParCodes(eq(ID),
                    eq(List.copyOf(ImportService.CONTROLES_RATTACHEMENT)));
        }

        @Test
        void rattachementPartielLaisseLeDoublonRestant() {
            ImportRapport rapport = service.rattacher(ID, rattachements(14, "123457"));

            assertThat(rapport.anomalies()).filteredOn(a -> a.code() == CodeAnomalie.NUMERO_DUPLIQUE).singleElement()
                    .satisfies(a -> assertThat(a.message()).contains("2 lignes (13, 15)"));
            assertThat(rapport.validable()).isFalse();
        }

        @Test
        void numeroRattacheInconnuDonneEtudiantInconnu() {
            ImportRapport rapport = service.rattacher(ID, rattachements(14, "123457", 15, "999999"));

            assertThat(rapport.anomalies()).filteredOn(a -> a.gravite() == Gravite.BLOQUANT).singleElement()
                    .satisfies(a -> {
                        assertThat(a.code()).isEqualTo(CodeAnomalie.ETUDIANT_INCONNU);
                        assertThat(a.ligneFichier()).isEqualTo(15);
                    });
        }

        @Test
        void ligneAbsenteDeLImportRefuseeEn400() {
            assertImportException(() -> service.rattacher(ID, rattachements(14, "123457", 99, "123458")),
                    HttpStatus.BAD_REQUEST, ImportService.RATTACHEMENT_INVALIDE);
            assertThat(lignes.get(1).getEtudiantNumeroRattache()).isNull();
        }

        @Test
        void ligneRattacheeDeuxFoisRefuseeEn400() {
            assertImportException(() -> service.rattacher(ID, rattachements(14, "123457", 14, "123458")),
                    HttpStatus.BAD_REQUEST, ImportService.RATTACHEMENT_INVALIDE);
        }

        @Test
        void importValideOuAnnuleRefuseEn409() {
            importPv.annuler();

            assertImportException(() -> service.rattacher(ID, rattachements(14, "123457")),
                    HttpStatus.CONFLICT, ImportService.IMPORT_NON_MODIFIABLE);
        }

        @Test
        void importInconnuEn404() {
            assertImportException(() -> service.rattacher(99L, rattachements(14, "123457")),
                    HttpStatus.NOT_FOUND, ImportService.IMPORT_INTROUVABLE);
        }
    }

    @Nested
    class Valider {

        @Test
        void refuseeEn409TantQuUneAnomalieBloquanteResteSansRienEcrire() {
            assertThatThrownBy(() -> service.valider(ID)).isInstanceOfSatisfying(ImportException.class, e -> {
                assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
                assertThat(e.getCode()).isEqualTo(ImportService.IMPORT_BLOQUE);
                assertThat(e.getBody().getDetail()).isEqualTo("Il reste 1 anomalie(s) BLOQUANT non résolue(s)");
            });
            verify(pvs, never()).save(any());
            assertThat(importPv.getStatut()).isEqualTo(StatutImport.EN_CONTROLE);
        }

        @Test
        void creeLePvEtSesNotesPuisValideLImport() {
            service.rattacher(ID, rattachements(14, "123457", 15, "123458"));

            PvResume resume = service.valider(ID);

            ArgumentCaptor<ProcesVerbal> captor = ArgumentCaptor.forClass(ProcesVerbal.class);
            verify(pvs).save(captor.capture());
            ProcesVerbal pv = captor.getValue();
            assertThat(pv.getImportId()).isEqualTo(ID);
            assertThat(pv.getSource()).isEqualTo(SourcePv.DIGIT_ROUND);
            assertThat(pv.getStatut()).isEqualTo(StatutPv.IMPORTE);
            assertThat(pv.isVerrouille()).isFalse();
            assertThat(pv.getLignes()).extracting(LignePv::getEtudiantNumero)
                    .containsExactly("123456", "123457", "123458");
            assertThat(pv.getLignes()).extracting(LignePv::getLigneFichier).containsExactly(13, 14, 15);
            assertThat(pv.getLignes().get(2).getNotes()).satisfiesExactly(
                    n -> assertThat(n.getElementCode()).isEqualTo("AIIR2105"),
                    n -> {
                        assertThat(n.getElementCode()).isEqualTo("AIIR2505");
                        assertThat(n.getValeur()).isEqualByComparingTo("3");
                        assertThat(n.getResultatSource()).isEqualTo("V");
                    });

            assertThat(importPv.getStatut()).isEqualTo(StatutImport.VALIDE);
            assertThat(resume).isEqualTo(new PvResume(5L, "2025-2026", null, null, "AIIR2005", 1, "1",
                    LocalDate.of(2026, 6, 23), SourcePv.DIGIT_ROUND, StatutPv.IMPORTE, null, false));
        }

        @Test
        void relanceLesControlesQuiOntPuChanger() {
            service.rattacher(ID, rattachements(14, "123457", 15, "123458"));

            service.valider(ID);

            verify(anomalieRepository).supprimerParCodes(eq(ID), eq(List.copyOf(ImportService.CONTROLES_VALIDATION)));
        }

        @Test
        void pvCreeEntreTempsParUnAutreImportRefuseEn409() {
            service.rattacher(ID, rattachements(14, "123457", 15, "123458"));
            when(pvs.findByObjetElpAndAnneeUniversitaireAndSessionAndNumeroPv(anyString(), anyString(), anyShort(), anyString()))
                    .thenReturn(Optional.of(ProcesVerbal.depuisDigitRound(8L, "2025-2026", "AIIR2005", (short) 1, "1", null)));

            assertImportException(() -> service.valider(ID), HttpStatus.CONFLICT, ImportService.IMPORT_BLOQUE);
            assertThat(anomalies).extracting(AnomalieImport::getCode).contains(CodeAnomalie.PV_DEJA_IMPORTE);
            verify(pvs, never()).save(any());
        }

        @Test
        void importDejaValideRefuseEn409() {
            importPv.valider();

            assertImportException(() -> service.valider(ID), HttpStatus.CONFLICT, ImportService.IMPORT_NON_MODIFIABLE);
        }
    }

    @Nested
    class Annuler {

        @Test
        void passeLImportAAnnule() {
            service.annuler(ID);

            assertThat(importPv.getStatut()).isEqualTo(StatutImport.ANNULE);
        }

        @Test
        void importValideNePeutPlusEtreAnnule() {
            importPv.valider();

            assertImportException(() -> service.annuler(ID), HttpStatus.CONFLICT, ImportService.IMPORT_NON_MODIFIABLE);
            assertThat(importPv.getStatut()).isEqualTo(StatutImport.VALIDE);
        }

        @Test
        void importDejaAnnuleRefuseEn409() {
            importPv.annuler();

            assertImportException(() -> service.annuler(ID), HttpStatus.CONFLICT, ImportService.IMPORT_NON_MODIFIABLE);
        }

        @Test
        void importInconnuEn404() {
            assertImportException(() -> service.annuler(99L), HttpStatus.NOT_FOUND, ImportService.IMPORT_INTROUVABLE);
        }
    }
}
