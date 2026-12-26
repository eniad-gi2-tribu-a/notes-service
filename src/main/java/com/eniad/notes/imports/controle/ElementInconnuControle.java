package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.domain.NoteImport;
import com.eniad.notes.integration.referentiel.ReferentielElements;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * ELEMENT_INCONNU (BLOQUANT) : code ELP absent du referentiel.
 * Un seul signalement par code, sur la premiere ligne ou il apparait ; le referentiel
 * n'est interroge qu'une fois par code.
 */
@Component
@Order(30)
public class ElementInconnuControle implements ControleImport {

    private final ReferentielElements referentiel;

    public ElementInconnuControle(ReferentielElements referentiel) {
        this.referentiel = referentiel;
    }

    @Override
    public CodeAnomalie code() {
        return CodeAnomalie.ELEMENT_INCONNU;
    }

    @Override
    public List<Signalement> controler(ContexteControle contexte) {
        // code -> premiere note rencontree et nombre de lignes
        Map<String, NoteImport> premiere = new LinkedHashMap<>();
        Map<String, Integer> occurrences = new LinkedHashMap<>();
        for (LigneImport ligne : contexte.lignes()) {
            for (NoteImport note : ligne.getNotes()) {
                premiere.putIfAbsent(note.getElementCode(), note);
                occurrences.merge(note.getElementCode(), 1, Integer::sum);
            }
        }

        List<Signalement> signalements = new ArrayList<>();
        premiere.forEach((code, note) -> {
            if (referentiel.trouver(code).isEmpty()) {
                String libelle = note.getLibelleLu() == null ? "" : " (" + note.getLibelleLu() + ")";
                signalements.add(Signalement.ligne(CodeAnomalie.ELEMENT_INCONNU, note.getLigne().getLigneFichier(),
                        "Code ELP %s%s absent du référentiel (%d ligne(s))"
                                .formatted(code, libelle, occurrences.get(code))));
            }
        });
        return signalements;
    }
}
