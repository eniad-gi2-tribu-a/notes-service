
package com.eniad.notes.note.web;

import com.eniad.notes.config.SecurityConfig;
import com.eniad.notes.note.dto.HistoriqueModificationDTO;
import com.eniad.notes.note.dto.ModificationNoteRequest;
import com.eniad.notes.note.service.NoteService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@WebMvcTest(NoteController.class)
@Import(SecurityConfig.class)
class NoteControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    NoteService noteService;

    @MockitoBean
    JwtDecoder jwtDecoder;

    private static org.springframework.test.web.servlet.request.RequestPostProcessor scolarite() {
        return jwt().jwt(j -> j.claim("preferred_username", "scolarite1"))
                .authorities(new SimpleGrantedAuthority("ROLE_SCOLARITE"));
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor enseignant() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ENSEIGNANT"));
    }

    @Test
    void scolaritePeutModifierUneNote() throws Exception {

        mvc.perform(put("/api/notes/12")
                .with(scolarite())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "pvId": 5,
                            "nouvelleNote": 14.50,
                            "auteur": "scolarite1",
                            "motif": "Correction apres reclamation"
                        }
                        """))
                .andExpect(status().isNoContent());

        verify(noteService).modifierNote(eq(12L), any(ModificationNoteRequest.class));
    }

    @Test
    void scolaritePeutConsulterHistorique() throws Exception {

        when(noteService.consulterHistorique(12L)).thenReturn(List.of(
                new HistoriqueModificationDTO(
                        1L,
                        new BigDecimal("12.00"),
                        new BigDecimal("14.50"),
                        "Correction apres reclamation",
                        "scolarite1",
                        Instant.parse("2026-12-23T10:00:00Z")
                )
        ));

        mvc.perform(get("/api/notes/12/historique").with(scolarite()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].ancienneValeur").value(12.00))
                .andExpect(jsonPath("$[0].nouvelleValeur").value(14.50))
                .andExpect(jsonPath("$[0].motif").value("Correction apres reclamation"))
                .andExpect(jsonPath("$[0].modifiePar").value("scolarite1"));

        verify(noteService).consulterHistorique(12L);
    }

    @Test
    void enseignantNePeutPasModifierUneNote() throws Exception {

        mvc.perform(put("/api/notes/12")
                .with(enseignant())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "pvId": 5,
                            "nouvelleNote": 14.50,
                            "auteur": "enseignant1",
                            "motif": "Correction"
                        }
                        """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(noteService);
    }

    @Test
    void enseignantNePeutPasConsulterHistorique() throws Exception {

        mvc.perform(get("/api/notes/12/historique").with(enseignant()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(noteService);
    }

    @Test
    void modificationSansJetonEstRefusee() throws Exception {

        mvc.perform(put("/api/notes/12")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "pvId": 5,
                            "nouvelleNote": 14.50,
                            "auteur": "scolarite1",
                            "motif": "Correction"
                        }
                        """))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(noteService);
    }

    @Test
    void historiqueSansJetonEstRefuse() throws Exception {

        mvc.perform(get("/api/notes/12/historique"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(noteService);
    }
}
