package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.domain.LigneImport;

import java.util.List;

/**
 * Sortie du processeur : la ligne de travail a enregistrer, et les champs dont des espaces
 * superflus ont ete retires (anomalie ESPACES_SUPERFLUS si la liste n'est pas vide).
 */
public record LigneATraiter(LigneImport ligne, List<String> champsAvecEspaces) {
}
