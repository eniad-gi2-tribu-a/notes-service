package com.eniad.notes.imports.web;

import com.eniad.notes.config.SecurityConfig;
import com.eniad.notes.imports.domain.Gravite;
import com.eniad.notes.imports.domain.StatutImport;
import com.eniad.notes.imports.dto.ImportRapport;
import com.eniad.notes.imports.dto.LigneApercu;
import com.eniad.notes.imports.dto.PageLignesImport;
import com.eniad.notes.imports.dto.RattachementRequest;
import com.eniad.notes.imports.service.ImportException;
import com.eniad.notes.imports.service.ImportService;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.domain.SourcePv;
import com.eniad.notes.pv.domain.StatutPv;
import com.eniad.notes.pv.dto.PvResume;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@WebMvcTest(ImportController.class)
@Import(SecurityConfig.class)
class ImportControllerTest {

    private static final MockMultipartFile FICHIER =
            new MockMultipartFile("fichier", "PV.TXT", MediaType.TEXT_PLAIN_VALUE, "contenu".getBytes());

    @Autowired
    MockMvc mvc;

    @MockitoBean
    ImportService importService;

    @MockitoBean
    JwtDecoder jwtDecoder;

    @Test
    void deposeLeFichierEtRenvoie201AvecLeRapport() throws Exception {
        when(importService.deposer(any(), eq("scolarite1"))).thenReturn(rapport(12L));

        mvc.perform(multipart("/api/imports/pv").file(FICHIER).with(scolarite()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/imports/12"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.nomFichier").value("PV.TXT"))
                .andExpect(jsonPath("$.statut").value("EN_CONTROLE"))
                .andExpect(jsonPath("$.sha256").value("ab".repeat(32)))
                .andExpect(jsonPath("$.resume.BLOQUANT").value(0))
                .andExpect(jsonPath("$.validable").value(true))
                .andExpect(jsonPath("$.anomalies").isEmpty());

        verify(importService).deposer(any(), eq("scolarite1"));
    }

    @Test
    void renvoie413EnProblemDetailsQuandLeFichierEstTropVolumineux() throws Exception {
        when(importService.deposer(any(), any())).thenThrow(new ImportException(
                HttpStatus.CONTENT_TOO_LARGE, "FICHIER_TROP_VOLUMINEUX", "trop gros"));

        mvc.perform(multipart("/api/imports/pv").file(FICHIER).with(scolarite()))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(413))
                .andExpect(jsonPath("$.code").value("FICHIER_TROP_VOLUMINEUX"))
                .andExpect(jsonPath("$.detail").value("trop gros"));
    }

    @Test
    void renvoie400SansLaPartieFichier() throws Exception {
        mvc.perform(multipart("/api/imports/pv").with(scolarite()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(importService);
    }

    @Test
    void renvoie403SansLeRoleScolarite() throws Exception {
        mvc.perform(multipart("/api/imports/pv").file(FICHIER)
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ENSEIGNANT"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(importService);
    }

    @Test
    void renvoie401SansJeton() throws Exception {
        mvc.perform(multipart("/api/imports/pv").file(FICHIER))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(importService);
    }

    @Test
    void lireRenvoieLeRapport() throws Exception {
        when(importService.rapport(12L)).thenReturn(rapport(12L));

        mvc.perform(get("/api/imports/12").with(scolarite()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.statut").value("EN_CONTROLE"));
    }

    @Test
    void lireRenvoie404EnProblemDetails() throws Exception {
        when(importService.rapport(99L)).thenThrow(new ImportException(
                HttpStatus.NOT_FOUND, "IMPORT_INTROUVABLE", "Import introuvable : 99"));

        mvc.perform(get("/api/imports/99").with(scolarite()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("IMPORT_INTROUVABLE"));
    }

    @Test
    void lireExigeLeRoleScolarite() throws Exception {
        mvc.perform(get("/api/imports/12")
                        .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ENSEIGNANT"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(importService);
    }

    @Test
    void lignesRenvoieUnePage() throws Exception {
        var ligne = new LigneApercu(13, "123456", "Nom", "Prenom", new BigDecimal("12.00"), "V",
                List.of(new LigneApercu.NoteApercu("AIIR2105", new BigDecimal("12.00"), "V")));
        when(importService.lignes(12L, 1, 5)).thenReturn(new PageLignesImport(1, 5, 22, 5, List.of(ligne)));

        mvc.perform(get("/api/imports/12/lignes").param("page", "1").param("size", "5").with(scolarite()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(22))
                .andExpect(jsonPath("$.content[0].ligneFichier").value(13))
                .andExpect(jsonPath("$.content[0].notes[0].elementCode").value("AIIR2105"));
    }

    @Test
    void lignesParDefautPage0Taille20() throws Exception {
        when(importService.lignes(12L, 0, 20)).thenReturn(new PageLignesImport(0, 20, 0, 0, List.of()));

        mvc.perform(get("/api/imports/12/lignes").with(scolarite()))
                .andExpect(status().isOk());

        verify(importService).lignes(12L, 0, 20);
    }

    @Test
    void lignesRefuseUneTailleOuUnePageInvalide() throws Exception {
        mvc.perform(get("/api/imports/12/lignes").param("size", "201").with(scolarite()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/imports/12/lignes").param("page", "-1").with(scolarite()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(importService);
    }

    @Test
    void rattacherRenvoieLeRapportMisAJour() throws Exception {
        when(importService.rattacher(eq(12L), any())).thenReturn(rapport(12L));

        mvc.perform(post("/api/imports/12/rattachements").with(scolarite())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"rattachements": [{"ligneFichier": 24, "etudiantNumero": "123478"}]}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12));

        verify(importService).rattacher(12L, new RattachementRequest(
                List.of(new RattachementRequest.Rattachement(24, "123478"))));
    }

    @Test
    void rattacherValideLaRequete() throws Exception {
        for (String corps : List.of(
                "{\"rattachements\": []}",
                "{}",
                "{\"rattachements\": [{\"ligneFichier\": 24, \"etudiantNumero\": \" \"}]}",
                "{\"rattachements\": [{\"ligneFichier\": 0, \"etudiantNumero\": \"123478\"}]}",
                "{\"rattachements\": [{\"etudiantNumero\": \"123478\"}]}",
                "{\"rattachements\": [{\"ligneFichier\": 24, \"etudiantNumero\": \"123456789012345678901\"}]}")) {
            mvc.perform(post("/api/imports/12/rattachements").with(scolarite())
                            .contentType(MediaType.APPLICATION_JSON).content(corps))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(importService);
    }

    @Test
    void validerRenvoie201AvecLePv() throws Exception {
        when(importService.valider(12L)).thenReturn(new PvResume(5L, "2025-2026", null, null, "AIIR2005", 1, "1",
                LocalDate.of(2026, 6, 23), SourcePv.DIGIT_ROUND, StatutPv.IMPORTE, null, false));

        mvc.perform(post("/api/imports/12/validation").with(scolarite()))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/pv/5"))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.statut").value("IMPORTE"))
                .andExpect(jsonPath("$.source").value("DIGIT_ROUND"));
    }

    @Test
    void validerRenvoie409TantQuIlResteUneAnomalieBloquante() throws Exception {
        when(importService.valider(12L)).thenThrow(new ImportException(HttpStatus.CONFLICT, "IMPORT_BLOQUE",
                "Il reste 1 anomalie(s) BLOQUANT non résolue(s)"));

        mvc.perform(post("/api/imports/12/validation").with(scolarite()))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("IMPORT_BLOQUE"))
                .andExpect(jsonPath("$.detail").value("Il reste 1 anomalie(s) BLOQUANT non résolue(s)"));
    }

    @Test
    void validationConcurrenteRenvoie409() throws Exception {
        when(importService.valider(12L)).thenThrow(
                new ObjectOptimisticLockingFailureException(ProcesVerbal.class, 12L));

        mvc.perform(post("/api/imports/12/validation").with(scolarite()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IMPORT_MODIFIE"));
    }

    @Test
    void annulerRenvoie204() throws Exception {
        mvc.perform(delete("/api/imports/12").with(scolarite()))
                .andExpect(status().isNoContent());

        verify(importService).annuler(12L);
    }

    @Test
    void annulerUnImportValideRenvoie409() throws Exception {
        org.mockito.Mockito.doThrow(new ImportException(HttpStatus.CONFLICT, "IMPORT_NON_MODIFIABLE", "L'import 12 est VALIDE"))
                .when(importService).annuler(12L);

        mvc.perform(delete("/api/imports/12").with(scolarite()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("IMPORT_NON_MODIFIABLE"));
    }

    @Test
    void lesDecisionsExigentLeRoleScolarite() throws Exception {
        var enseignant = jwt().authorities(new SimpleGrantedAuthority("ROLE_ENSEIGNANT"));
        mvc.perform(post("/api/imports/12/validation").with(enseignant)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/imports/12").with(enseignant)).andExpect(status().isForbidden());
        mvc.perform(post("/api/imports/12/rattachements").with(enseignant)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rattachements\": [{\"ligneFichier\": 24, \"etudiantNumero\": \"1\"}]}"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(importService);
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor scolarite() {
        return jwt().jwt(j -> j.claim("preferred_username", "scolarite1"))
                .authorities(new SimpleGrantedAuthority("ROLE_SCOLARITE"));
    }

    private static ImportRapport rapport(Long id) {
        return new ImportRapport(id, "PV.TXT", 7, "ab".repeat(32), null,
                Instant.parse("2026-06-23T13:08:00Z"), "scolarite1", StatutImport.EN_CONTROLE,
                new ImportRapport.Entete(null, null, null, null, null), 0,
                Map.of(Gravite.BLOQUANT, 0L, Gravite.A_VERIFIER, 0L, Gravite.CORRIGE, 0L),
                true, List.of());
    }
}
