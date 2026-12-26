
package com.eniad.notes.note;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import com.eniad.notes.note.web.NoteController;
import com.eniad.notes.note.dto.ModificationNoteRequest;
import com.eniad.notes.note.service.NoteService;
import com.eniad.notes.note.dto.HistoriqueModificationDTO;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@WebMvcTest(NoteController.class)
@AutoConfigureMockMvc(addFilters = false)
class NoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NoteService noteService;

    // Test 1 : Modifier une note
    @Test
    void testModifierNote() throws Exception {

        String json = """
            {
                "pvId": 1,
                "nouvelleNote": 15.00,
                "motif": "Correction apres reclamation",
                "auteur": "ENS001"
            }
            """;

        doNothing().when(noteService)
                .modifierNote(eq(1L), any(ModificationNoteRequest.class));

        mockMvc.perform(put("/api/notes/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json))
                .andExpect(status().isNoContent());

        verify(noteService)
                .modifierNote(eq(1L), any(ModificationNoteRequest.class));
    }

    // Test 2 : Consulter l'historique
    @Test
    void testConsulterHistorique() throws Exception {

        HistoriqueModificationDTO historique =
                new HistoriqueModificationDTO(
                        1L,
                        new BigDecimal("12.00"),
                        new BigDecimal("15.00"),
                        "Correction apres reclamation",
                        "ENS001",
                        Instant.parse("2026-12-23T14:23:22.877835Z")
                );

        when(noteService.consulterHistorique(1L))
                .thenReturn(List.of(historique));

        mockMvc.perform(get("/api/notes/1/historique"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].ancienneValeur").value(12.00))
                .andExpect(jsonPath("$[0].nouvelleValeur").value(15.00))
                .andExpect(jsonPath("$[0].motif")
                        .value("Correction apres reclamation"))
                .andExpect(jsonPath("$[0].modifiePar").value("ENS001"));

        verify(noteService).consulterHistorique(1L);
    }
}


