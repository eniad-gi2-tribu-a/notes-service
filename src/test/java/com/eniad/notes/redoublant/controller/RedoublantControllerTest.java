package com.eniad.notes.redoublant.controller;

import com.eniad.notes.redoublant.dto.ArretResultDto;
import com.eniad.notes.redoublant.dto.ModuleARepasseDto;
import com.eniad.notes.redoublant.dto.RedoublantDto;
import com.eniad.notes.redoublant.exception.ArretDejaEffectueException;
import com.eniad.notes.redoublant.exception.AucunPvException;
import com.eniad.notes.redoublant.exception.PvNonDefinitifException;
import com.eniad.notes.redoublant.exception.PvNonDelibereException;
import com.eniad.notes.redoublant.service.RedoublantService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RedoublantController.class)
@Import(com.eniad.notes.redoublant.exception.RedoublantExceptionHandler.class)
@AutoConfigureMockMvc(addFilters = false)
class RedoublantControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RedoublantService service;

    // GET /api/notes/redoublants 

    @Test
    @WithMockUser(roles = "SCOLARITE")
    void get_scolarite_retourne200EtListe() throws Exception {
        RedoublantDto dto = new RedoublantDto(
                "2024001", "Ali", "Ahmed", "2025-2026", "GINF",
                List.of(new ModuleARepasseDto("M1", "S1", new BigDecimal("08.00"), "NON_VALIDE"))
        );
        when(service.consulter("2025-2026", "GINF")).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/notes/redoublants")
                        .param("annee", "2025-2026")
                        .param("filiere", "GINF"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroEtudiant").value("2024001"))
                .andExpect(jsonPath("$[0].nom").value("Ali"))
                .andExpect(jsonPath("$[0].modulesARepasse[0].elementCode").value("M1"));
    }

    @Test
    @WithMockUser(roles = "COORDONNATEUR")
    void get_coordonnateur_autorise() throws Exception {
        when(service.consulter(any(), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/notes/redoublants")
                        .param("annee", "2025-2026")
                        .param("filiere", "GINF"))
                .andExpect(status().isOk());
    }
    /*
    @Test
    @WithMockUser(roles = "ETUDIANT")
    void get_etudiant_interdit() throws Exception {
        mockMvc.perform(get("/api/notes/redoublants")
                        .param("annee", "2025-2026")
                        .param("filiere", "GINF"))
                .andExpect(status().isForbidden());
    }*/

    @Test
    @WithMockUser(roles = "SCOLARITE")
    void get_pvNonDelibere_retourne409() throws Exception {
        when(service.consulter(any(), any()))
                .thenThrow(new PvNonDelibereException("2025-2026", "GINF", "2024001", "S2"));

        mockMvc.perform(get("/api/notes/redoublants")
                        .param("annee", "2025-2026")
                        .param("filiere", "GINF"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("PV non délibéré"));
    }

    // POST /api/notes/redoublants/{annee}/arret 

    @Test
    @WithMockUser(roles = "SCOLARITE")
    void post_scolarite_succes_retourne200() throws Exception {
        ArretResultDto result = new ArretResultDto(
                "2025-2026", "GINF", Instant.parse("2026-06-30T10:00:00Z"),
                "scolarite", 3
        );
        when(service.arreterListe(eq("2025-2026"), eq("GINF"), any())).thenReturn(result);

        mockMvc.perform(post("/api/notes/redoublants/{annee}/arret", "2025-2026")
                        .param("filiere", "GINF"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombreRedoublants").value(3))
                .andExpect(jsonPath("$.auteur").value("scolarite"));
    }
    /*
    @Test
    @WithMockUser(roles = "DIRECTION")
    void post_direction_interdit() throws Exception {
        mockMvc.perform(post("/api/notes/redoublants/{annee}/arret", "2025-2026")
                        .param("filiere", "GINF"))
                .andExpect(status().isForbidden());
    }*/

    @Test
    @WithMockUser(roles = "SCOLARITE")
    void post_pvNonDefinitif_retourne409() throws Exception {
        when(service.arreterListe(any(), any(), any()))
                .thenThrow(new PvNonDefinitifException("2025-2026", "GINF"));

        mockMvc.perform(post("/api/notes/redoublants/{annee}/arret", "2025-2026")
                        .param("filiere", "GINF"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("PV non définitif"));
    }

    @Test
    @WithMockUser(roles = "SCOLARITE")
    void post_aucunPv_retourne404() throws Exception {
        when(service.arreterListe(any(), any(), any()))
                .thenThrow(new AucunPvException("2025-2026", "GINF"));

        mockMvc.perform(post("/api/notes/redoublants/{annee}/arret", "2025-2026")
                        .param("filiere", "GINF"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Aucun PV trouvé"));
    }

    @Test
    @WithMockUser(roles = "SCOLARITE")
    void post_arretDejaEffectue_retourne409() throws Exception {
        when(service.arreterListe(any(), any(), any()))
                .thenThrow(new ArretDejaEffectueException("2025-2026", "GINF"));

        mockMvc.perform(post("/api/notes/redoublants/{annee}/arret", "2025-2026")
                        .param("filiere", "GINF"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Arrêt déjà effectué"));
    }
}