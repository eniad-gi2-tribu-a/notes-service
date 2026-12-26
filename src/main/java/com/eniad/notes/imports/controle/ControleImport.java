package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;

import java.util.List;

/**
 * F17, etape 5 : un controle des lignes d'un import, qui produit des anomalies.
 * Les controles lisent les tables de travail et n'ecrivent rien ; ils peuvent donc etre
 * relances apres un rattachement.
 */
public interface ControleImport {

    /** Le code des anomalies produites ; sert a relancer un controle seul. */
    CodeAnomalie code();

    List<Signalement> controler(ContexteControle contexte);
}
