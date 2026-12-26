package com.eniad.notes.imports.service;

import com.eniad.notes.config.EniadProperties;
import com.eniad.notes.imports.PvTestData;
import com.eniad.notes.imports.batch.FormatPvException;
import com.eniad.notes.imports.batch.ImportPvJobLauncher;
import com.eniad.notes.imports.domain.FichierImport;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.StatutImport;
import com.eniad.notes.imports.dto.ImportRapport;
import com.eniad.notes.imports.repository.AnomalieImportRepository;
import com.eniad.notes.imports.repository.FichierImportRepository;
import com.eniad.notes.imports.repository.ImportPvRepository;
import com.eniad.notes.imports.repository.LigneImportRepository;
import com.eniad.notes.imports.service.ImportException;
import com.eniad.notes.imports.service.ImportService;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.batch.infrastructure.support.transaction.ResourcelessTransactionManager;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Depot : controles du fichier, enregistrement de l'import et de son contenu, lancement de
 * importPvJob. La lecture du fichier et les controles sont testes avec le job (ImportPvJobTest).
 */
class ImportServiceTest {

    private static final Instant MAINTENANT = Instant.parse("2026-06-23T13:08:00Z");
    private static final long ID = 42L;

    private ImportPvRepository repository;
    private FichierImportRepository fichierRepository;
    private ImportPvJobLauncher jobLauncher;
    private EniadProperties properties;
    private ImportService service;

    @BeforeEach
    void setUp() {
        repository = mock(ImportPvRepository.class);
        when(repository.save(any(ImportPv.class))).thenAnswer(inv -> {
            ImportPv importPv = inv.getArgument(0);
            ReflectionTestUtils.setField(importPv, "id", ID);
            when(repository.findById(ID)).thenReturn(Optional.of(importPv));
            return importPv;
        });
        fichierRepository = mock(FichierImportRepository.class);
        AnomalieImportRepository anomalieRepository = mock(AnomalieImportRepository.class);
        when(anomalieRepository.findRapport(ID)).thenReturn(List.of());
        jobLauncher = mock(ImportPvJobLauncher.class);
        properties = new EniadProperties();
        properties.getImport().setTailleMaxKo(64);
        service = new ImportService(repository, anomalieRepository, mock(LigneImportRepository.class),
                mock(ProcesVerbalRepository.class), fichierRepository, jobLauncher, List.of(), properties,
                new ResourcelessTransactionManager(), Clock.fixed(MAINTENANT, ZoneOffset.UTC));
    }

    @Test
    void enregistreLImportEtSonContenuPuisLanceLeJob() throws Exception {
        byte[] contenu = PvTestData.pv().texte().getBytes(StandardCharsets.UTF_8);

        ImportRapport rapport = service.deposer(fichier(contenu), "scolarite1");

        ImportPv enregistre = importEnregistre();
        assertThat(enregistre.getStatut()).isEqualTo(StatutImport.EN_CONTROLE);
        assertThat(enregistre.getNomFichier()).isEqualTo("PV.TXT");
        assertThat(enregistre.getTailleOctets()).isEqualTo(contenu.length);
        assertThat(enregistre.getSha256()).isEqualTo(
                HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenu)));
        assertThat(enregistre.getAuteur()).isEqualTo("scolarite1");
        assertThat(enregistre.getDateImport()).isEqualTo(MAINTENANT);

        ArgumentCaptor<FichierImport> fichier = ArgumentCaptor.forClass(FichierImport.class);
        InOrder ordre = inOrder(repository, fichierRepository, jobLauncher);
        ordre.verify(repository).save(any(ImportPv.class));
        ordre.verify(fichierRepository).save(fichier.capture());
        ordre.verify(jobLauncher).lancer(ID);
        assertThat(fichier.getValue().getImportId()).isEqualTo(ID);
        assertThat(fichier.getValue().getContenu()).isEqualTo(contenu);

        // Le rapport est relu apres le job.
        assertThat(rapport.id()).isEqualTo(ID);
        assertThat(rapport.statut()).isEqualTo(StatutImport.EN_CONTROLE);
    }

    @Test
    void refuseUnFichierQuiNEstPasUnPvEn400EtSupprimeLImport() {
        doThrow(new FormatPvException("Marqueur XX_DEBUT_PV_XX introuvable")).when(jobLauncher).lancer(ID);

        assertThatThrownBy(() -> service.deposer(fichier("abc".getBytes(StandardCharsets.UTF_8)), "s"))
                .isInstanceOfSatisfying(ImportException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getCode()).isEqualTo(ImportService.FORMAT_PV_INVALIDE);
                    assertThat(e.getBody().getDetail()).contains("XX_DEBUT_PV_XX");
                });
        verify(repository).deleteById(ID);
    }

    @Test
    void echecDuJobSupprimeLImportEtRemonteLErreur() {
        IllegalStateException echec = new IllegalStateException("importPvJob terminé en FAILED");
        doThrow(echec).when(jobLauncher).lancer(ID);

        assertThatThrownBy(() -> service.deposer(fichier(PvTestData.exemple()), "s")).isSameAs(echec);
        verify(repository).deleteById(ID);
    }

    @Test
    void accepteUnFichierDeExactementLaTailleMaximale() {
        properties.getImport().setTailleMaxKo(4);
        byte[] pv = PvTestData.pv().blocs(1).texte().getBytes(StandardCharsets.UTF_8);
        assertThat(pv.length).isLessThan(4096);
        byte[] contenu = Arrays.copyOf(pv, 4096);
        Arrays.fill(contenu, pv.length, contenu.length, (byte) ' ');

        service.deposer(fichier(contenu), "scolarite1");

        verify(repository).save(any(ImportPv.class));
        verify(jobLauncher).lancer(ID);
    }

    @Test
    void refuseUnFichierTropVolumineuxEn413() {
        properties.getImport().setTailleMaxKo(4);

        assertThatThrownBy(() -> service.deposer(fichier(new byte[4097]), "scolarite1"))
                .isInstanceOfSatisfying(ImportException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.CONTENT_TOO_LARGE);
                    assertThat(e.getCode()).isEqualTo(ImportService.FICHIER_TROP_VOLUMINEUX);
                });
        verify(repository, never()).save(any());
        verifyNoInteractions(jobLauncher);
    }

    @Test
    void refuseUnFichierVideEn400() {
        assertThatThrownBy(() -> service.deposer(fichier(new byte[0]), "scolarite1"))
                .isInstanceOfSatisfying(ImportException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getCode()).isEqualTo(ImportService.FICHIER_VIDE);
                });
        verify(repository, never()).save(any());
        verify(jobLauncher, never()).lancer(anyLong());
    }

    @Test
    void neGardeQueLeNomDuFichierSansLeChemin() {
        var fichier = new MockMultipartFile("fichier", "C:/Users/x/../PV.TXT", "text/plain",
                PvTestData.pv().texte().getBytes(StandardCharsets.UTF_8));

        service.deposer(fichier, "scolarite1");

        assertThat(importEnregistre().getNomFichier()).isEqualTo("PV.TXT");
    }

    private ImportPv importEnregistre() {
        ArgumentCaptor<ImportPv> captor = ArgumentCaptor.forClass(ImportPv.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    private static MockMultipartFile fichier(byte[] contenu) {
        return new MockMultipartFile("fichier", "PV.TXT", "text/plain", contenu);
    }
}
