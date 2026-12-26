package com.eniad.notes.imports.domain;

/** Cycle de vie d'un import : EN_CONTROLE puis VALIDE (PV cree) ou ANNULE. */
public enum StatutImport {
    EN_CONTROLE,
    VALIDE,
    ANNULE
}
