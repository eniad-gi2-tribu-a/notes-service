package com.eniad.notes.imports.controle;

import com.eniad.notes.config.EniadProperties;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.domain.NoteImport;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * ELIMINATOIRE_VALIDE (A_VERIFIER) : note sous le seuil eliminatoire
 * (eniad.deliberation.seuil-eliminatoire, 5 par defaut) avec le resultat Digit Round « V ».
 */
@Component
@Order(40)
public class EliminatoireValideControle implements ControleImport {

    static final String RESULTAT_VALIDE = "V";

    private final EniadProperties properties;

    public EliminatoireValideControle(EniadProperties properties) {
        this.properties = properties;
    }

    @Override
    public CodeAnomalie code() {
        return CodeAnomalie.ELIMINATOIRE_VALIDE;
    }

    @Override
    public List<Signalement> controler(ContexteControle contexte) {
        BigDecimal seuil = properties.getDeliberation().getSeuilEliminatoire();
        List<Signalement> signalements = new ArrayList<>();
        for (LigneImport ligne : contexte.lignes()) {
            for (NoteImport note : ligne.getNotes()) {
                if (note.getValeur() != null && note.getValeur().compareTo(seuil) < 0
                        && RESULTAT_VALIDE.equalsIgnoreCase(note.getResultatSource())) {
                    signalements.add(Signalement.ligne(CodeAnomalie.ELIMINATOIRE_VALIDE, ligne.getLigneFichier(),
                            "%s (%s) : %s/20, sous le seuil éliminatoire de %s, mais validé « V » dans Digit Round"
                                    .formatted(note.getLibelleLu(), note.getElementCode(),
                                            note.getValeur().stripTrailingZeros().toPlainString(),
                                            seuil.stripTrailingZeros().toPlainString())));
                }
            }
        }
        return signalements;
    }
}
