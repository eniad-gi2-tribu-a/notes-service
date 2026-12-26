package com.eniad.notes.imports.dto;

import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.domain.NoteImport;

import java.math.BigDecimal;
import java.util.List;

/** Schema LigneImport du contrat : une ligne lue dans le fichier, avec ses notes. */
public record LigneApercu(
        int ligneFichier,
        String etudiantNumero,
        String nomLu,
        String prenomLu,
        BigDecimal noteSemestreSource,
        String resultatSource,
        List<NoteApercu> notes) {

    public record NoteApercu(String elementCode, BigDecimal valeur, String resultatSource) {

        static NoteApercu of(NoteImport note) {
            return new NoteApercu(note.getElementCode(), note.getValeur(), note.getResultatSource());
        }
    }

    public static LigneApercu of(LigneImport ligne) {
        return new LigneApercu(
                ligne.getLigneFichier(),
                ligne.getEtudiantNumero(),
                ligne.getNomLu(),
                ligne.getPrenomLu(),
                ligne.getNoteSemestreSource(),
                ligne.getResultatSource(),
                ligne.getNotes().stream().map(NoteApercu::of).toList());
    }
}
