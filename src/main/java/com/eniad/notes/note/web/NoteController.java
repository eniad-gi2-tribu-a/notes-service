package com.eniad.notes.note.web;

import com.eniad.notes.note.dto.HistoriqueModificationDTO;
import com.eniad.notes.note.dto.ModificationNoteRequest;
import com.eniad.notes.note.service.NoteService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteService noteService;

    public NoteController(NoteService noteService) {
        this.noteService = noteService;
    }

    @PutMapping("/{noteId}")
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<Void> modifierNote(
            @PathVariable Long noteId,
            @Valid @RequestBody ModificationNoteRequest request) {

        noteService.modifierNote(noteId, request);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{noteId}/historique")
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<List<HistoriqueModificationDTO>> consulterHistorique(
            @PathVariable Long noteId) {

        return ResponseEntity.ok(
                noteService.consulterHistorique(noteId)
        );
    }
}