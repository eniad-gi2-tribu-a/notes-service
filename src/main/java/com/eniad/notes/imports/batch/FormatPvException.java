package com.eniad.notes.imports.batch;

/** Le fichier n'a pas la structure d'un PV Digit Round (marqueurs, en-tete ou colonnes manquants). */
public class FormatPvException extends RuntimeException {

    public FormatPvException(String message) {
        super(message);
    }
}
