package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;

/**
 * Une anomalie trouvee par un controle, avant enregistrement.
 *
 * @param ligneFichier ligne concernee, ou null pour une anomalie qui porte sur tout le fichier
 */
public record Signalement(CodeAnomalie code, Integer ligneFichier, String message) {

    public static Signalement ligne(CodeAnomalie code, int ligneFichier, String message) {
        return new Signalement(code, ligneFichier, message);
    }

    public static Signalement fichier(CodeAnomalie code, String message) {
        return new Signalement(code, null, message);
    }
}
