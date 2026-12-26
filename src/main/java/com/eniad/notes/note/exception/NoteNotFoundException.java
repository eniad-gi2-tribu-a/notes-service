package com.eniad.notes.note.exception;

public class NoteNotFoundException extends RuntimeException {

    public NoteNotFoundException(Long noteId) {
        super("Note introuvable avec l'identifiant : " + noteId);
    }
}