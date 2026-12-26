
package com.eniad.notes.note;
import com.eniad.notes.note.service.NoteService;
import com.eniad.notes.note.dto.ModificationNoteRequest;
import com.eniad.notes.note.repository.ModificationNoteRepository;
import com.eniad.notes.pv.repository.NoteRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NoteServiceTest {

    @Mock
    private NoteRepository noteRepository;

    @Mock
    private ModificationNoteRepository modificationRepository;

    @InjectMocks
    private NoteService noteService;

    private ModificationNoteRequest request;

    @BeforeEach
    void setUp() {
        request = new ModificationNoteRequest();
        request.setNouvelleNote(new BigDecimal("15"));
        request.setMotif("Erreur de saisie");
        request.setAuteur("ENS001");
    }

    // Test 1 : note négative
    @Test
    void testNoteNegative() {

        request.setNouvelleNote(new BigDecimal("-2"));

        assertThrows(IllegalArgumentException.class,
                () -> noteService.modifierNote(1L, request));

        verifyNoInteractions(noteRepository, modificationRepository);
    }

    // Test 2 : note supérieure à 20
    @Test
    void testNoteSuperieureA20() {

        request.setNouvelleNote(new BigDecimal("22"));

        assertThrows(IllegalArgumentException.class,
                () -> noteService.modifierNote(1L, request));

        verifyNoInteractions(noteRepository, modificationRepository);
    }

    // Test 3 : motif vide
    @Test
    void testMotifVide() {

        request.setMotif(" ");

        assertThrows(IllegalArgumentException.class,
                () -> noteService.modifierNote(1L, request));

        verifyNoInteractions(noteRepository, modificationRepository);
    }

    // Test 4 : note inexistante
    @Test
    void testNoteIntrouvable() {

        when(noteRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class,
                () -> noteService.modifierNote(1L, request));

        verify(noteRepository).findById(1L);
        verifyNoInteractions(modificationRepository);
    }
}
