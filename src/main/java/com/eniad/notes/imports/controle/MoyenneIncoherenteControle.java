package com.eniad.notes.imports.controle;

import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.domain.NoteImport;
import com.eniad.notes.integration.referentiel.ElementReferentiel;
import com.eniad.notes.integration.referentiel.ReferentielElements;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * MOYENNE_INCOHERENTE (A_VERIFIER). La moyenne recalculee d'une ligne est
 * Σ (coefficient × note du module) / Σ coefficients, sur les modules de la ligne
 * (les elements d'un module, comme Francais et Anglais pour LTC 2, ne comptent pas).
 * <ul>
 *   <li>Si la note de semestre du fichier est la meme sur toutes les lignes alors que les
 *       moyennes recalculees varient : un seul signalement pour le fichier.</li>
 *   <li>Sinon, un signalement par ligne dont la note du fichier s'ecarte de plus de 0,01
 *       de la moyenne recalculee.</li>
 * </ul>
 * Une ligne dont une note de module est invalide ou un module inconnu du referentiel n'est
 * pas recalculee : NOTE_INVALIDE ou ELEMENT_INCONNU la signalent deja.
 */
@Component
@Order(70)
public class MoyenneIncoherenteControle implements ControleImport {

    static final BigDecimal TOLERANCE = new BigDecimal("0.01");

    private final ReferentielElements referentiel;

    public MoyenneIncoherenteControle(ReferentielElements referentiel) {
        this.referentiel = referentiel;
    }

    @Override
    public CodeAnomalie code() {
        return CodeAnomalie.MOYENNE_INCOHERENTE;
    }

    @Override
    public List<Signalement> controler(ContexteControle contexte) {
        Map<String, Optional<ElementReferentiel>> cache = new HashMap<>();
        Map<LigneImport, BigDecimal> recalculees = new LinkedHashMap<>();
        for (LigneImport ligne : contexte.lignes()) {
            if (ligne.getNoteSemestreSource() != null) {
                recalculer(ligne, cache).ifPresent(m -> recalculees.put(ligne, m));
            }
        }
        if (recalculees.isEmpty()) {
            return List.of();
        }

        long notesFichier = recalculees.keySet().stream()
                .map(l -> l.getNoteSemestreSource().stripTrailingZeros()).distinct().count();
        List<BigDecimal> distinctes = recalculees.values().stream()
                .map(BigDecimal::stripTrailingZeros).distinct().sorted().toList();
        if (recalculees.size() > 1 && notesFichier == 1 && distinctes.size() > 1) {
            BigDecimal note = recalculees.keySet().iterator().next().getNoteSemestreSource();
            return List.of(Signalement.fichier(CodeAnomalie.MOYENNE_INCOHERENTE,
                    "Note de semestre identique (%s) sur les %d lignes alors que les moyennes recalculées varient (de %s à %s)"
                            .formatted(note.toPlainString(), recalculees.size(),
                                    deux(distinctes.get(0)), deux(distinctes.get(distinctes.size() - 1)))));
        }

        List<Signalement> signalements = new ArrayList<>();
        recalculees.forEach((ligne, moyenne) -> {
            if (ligne.getNoteSemestreSource().subtract(moyenne).abs().compareTo(TOLERANCE) > 0) {
                signalements.add(Signalement.ligne(CodeAnomalie.MOYENNE_INCOHERENTE, ligne.getLigneFichier(),
                        "Note de semestre du fichier %s, moyenne recalculée %s"
                                .formatted(ligne.getNoteSemestreSource().toPlainString(), deux(moyenne))));
            }
        });
        return signalements;
    }

    /** Moyenne ponderee des modules de la ligne, a 2 decimales ; vide si elle ne peut pas etre calculee. */
    private Optional<BigDecimal> recalculer(LigneImport ligne, Map<String, Optional<ElementReferentiel>> cache) {
        BigDecimal somme = BigDecimal.ZERO;
        BigDecimal coefficients = BigDecimal.ZERO;
        for (NoteImport note : ligne.getNotes()) {
            Optional<ElementReferentiel> element = cache.computeIfAbsent(note.getElementCode(), referentiel::trouver);
            if (element.isEmpty()) {
                return Optional.empty();
            }
            if (!element.get().estModule()) {
                continue;
            }
            if (note.getValeur() == null) {
                return Optional.empty();
            }
            somme = somme.add(note.getValeur().multiply(element.get().coefficient()));
            coefficients = coefficients.add(element.get().coefficient());
        }
        if (coefficients.signum() == 0) {
            return Optional.empty();
        }
        return Optional.of(somme.divide(coefficients, 2, RoundingMode.HALF_UP));
    }

    private static String deux(BigDecimal valeur) {
        return valeur.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
