package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.LigneImport;

import java.util.List;

/** Ce qu'un controle examine : l'import (en-tete, empreinte) et ses lignes lues. */
public record ContexteControle(ImportPv importPv, List<LigneImport> lignes) {
}
