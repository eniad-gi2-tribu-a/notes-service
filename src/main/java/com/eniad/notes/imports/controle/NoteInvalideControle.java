package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.domain.NoteImport;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * NOTE_INVALIDE (BLOQUANT) : note absente, non numerique ou hors [0 ; 20].
 * La lecture a garde le texte du fichier et mis la valeur a null ; on le signale ici,
 * pour la note de semestre et pour chaque element present (code ELP renseigne).
 */
@Component
@Order(10)
public class NoteInvalideControle implements ControleImport {

    @Override
    public CodeAnomalie code() {
        return CodeAnomalie.NOTE_INVALIDE;
    }

    @Override
    public List<Signalement> controler(ContexteControle contexte) {
        List<Signalement> signalements = new ArrayList<>();
        for (LigneImport ligne : contexte.lignes()) {
            if (ligne.getNoteSemestreSource() == null) {
                signalements.add(Signalement.ligne(CodeAnomalie.NOTE_INVALIDE, ligne.getLigneFichier(),
                        "Note de semestre " + probleme(ligne.getNoteSemestreBrute())));
            }
            for (NoteImport note : ligne.getNotes()) {
                if (note.getValeur() == null) {
                    signalements.add(Signalement.ligne(CodeAnomalie.NOTE_INVALIDE, ligne.getLigneFichier(),
                            "Note de %s%s %s".formatted(note.getElementCode(), libelle(note),
                                    probleme(note.getValeurBrute()))));
                }
            }
        }
        return signalements;
    }

    private static String probleme(String brut) {
        return brut == null ? "absente" : "invalide : « %s » n'est pas une note entre 0 et 20".formatted(brut);
    }

    private static String libelle(NoteImport note) {
        return note.getLibelleLu() == null ? "" : " (" + note.getLibelleLu() + ")";
    }
}
