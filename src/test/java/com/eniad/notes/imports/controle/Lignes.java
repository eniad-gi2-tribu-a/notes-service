package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.batch.LecteurLignesPv;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.LigneImport;

import java.time.Instant;
import java.util.List;

/** Construction d'imports et de lignes pour les tests des controles. */
final class Lignes {

    private Lignes() {
    }

    static ImportPv importPv() {
        ImportPv importPv = new ImportPv("PV.TXT", 100, "ab".repeat(32), "scolarite1", Instant.EPOCH);
        importPv.renseignerEntete("2025-2026", (short) 1, "AIIR2005", "1", null);
        return importPv;
    }

    /** Ligne avec la note de semestre donnee (texte du fichier, convertie comme a la lecture). */
    static LigneImport ligne(ImportPv importPv, int ligneFichier, String numero, String noteSemestre) {
        return new LigneImport(importPv, ligneFichier, numero, "Nom", "Prenom", noteSemestre,
                LecteurLignesPv.convertirNote(noteSemestre), "V");
    }

    static LigneImport ligne(ImportPv importPv, int ligneFichier, String numero) {
        return ligne(importPv, ligneFichier, numero, "12.00");
    }

    /** Ajoute une note (texte du fichier, convertie comme a la lecture). */
    static LigneImport note(LigneImport ligne, String code, String libelle, String brute, String resultat) {
        ligne.ajouterNote(ligne.getNotes().size() + 1, code, libelle, brute, LecteurLignesPv.convertirNote(brute),
                resultat);
        return ligne;
    }

    static ContexteControle contexte(ImportPv importPv, LigneImport... lignes) {
        return new ContexteControle(importPv, List.of(lignes));
    }
}
