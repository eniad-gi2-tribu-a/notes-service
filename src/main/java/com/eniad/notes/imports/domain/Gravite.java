package com.eniad.notes.imports.domain;

public enum Gravite {
    /** Empeche la validation tant que l'anomalie n'est pas resolue. */
    BLOQUANT,
    /** Signalee a la scolarite, n'empeche pas la validation. */
    A_VERIFIER,
    /** Corrigee automatiquement pendant la lecture, pour information. */
    CORRIGE
}
