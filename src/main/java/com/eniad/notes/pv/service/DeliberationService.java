
package com.eniad.notes.pv.service;

import com.eniad.notes.config.EniadProperties;
import com.eniad.notes.integration.referentiel.ElementReferentiel;
import com.eniad.notes.integration.referentiel.ReferentielElements;
import com.eniad.notes.pv.deliberation.MoteurDeliberation;
import com.eniad.notes.pv.deliberation.ResultatModule;
import com.eniad.notes.pv.domain.AnomalieDeliberation;
import com.eniad.notes.pv.domain.LignePv;
import com.eniad.notes.pv.domain.Note;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.domain.ResultatModuleEntity;
import com.eniad.notes.pv.domain.StatutPv;
import com.eniad.notes.pv.repository.AnomalieDeliberationRepository;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

@Service
public class DeliberationService {

    private static final String MODULE_LTC2 = "AIIR2605";

    private static final Set<String> ELEMENTS_LTC2 =
            Set.of("AIIR2615", "AIIR2625");

    private static final String CODE_ANOMALIE =
            "ELIMINATOIRE_VALIDE";

    private static final String CODE_ANOMALIE_MOYENNE =
            "MOYENNE_SEMESTRE_INCOHERENTE";

    private static final String CODE_ANOMALIE_RESULTAT =
            "RESULTAT_SEMESTRE_INCOHERENT";

    private static final BigDecimal TOLERANCE_MOYENNE =
            new BigDecimal("0.01");

    private final ProcesVerbalRepository pvRepository;
    private final ReferentielElements referentiel;
    private final MoteurDeliberation moteur;
    private final AnomalieDeliberationRepository anomalieRepository;
    private final EniadProperties eniadProperties;

    @PersistenceContext
    private EntityManager entityManager;

    public DeliberationService(
            ProcesVerbalRepository pvRepository,
            ReferentielElements referentiel,
            MoteurDeliberation moteur,
            AnomalieDeliberationRepository anomalieRepository,
            EniadProperties eniadProperties) {

        this.pvRepository = pvRepository;
        this.referentiel = referentiel;
        this.moteur = moteur;
        this.anomalieRepository = anomalieRepository;
        this.eniadProperties = eniadProperties;
    }

    /**
     * Lance la deliberation de toutes les lignes d'un PV.
     */
    @Transactional
    public void deliberer(Long pvId) {

        ProcesVerbal pv = pvRepository.findAvecLignesEtNotesById(pvId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Aucun PV trouve avec l'identifiant : " + pvId
                ));

        // 1. Refuser un PV verrouille.
        if (pv.isVerrouille()) {
            throw new IllegalStateException(
                    "Impossible de deliberer un PV verrouille."
            );
        }

        // 2. Refuser un PV publie ou definitif.
        if (pv.getStatut() == StatutPv.PUBLIE
                || pv.getStatut() == StatutPv.DEFINITIF) {

            throw new IllegalStateException(
                    "Impossible de deliberer un PV publie ou definitif."
            );
        }

        // 3. Refuser une nouvelle deliberation sans modification des notes.
        if (pv.getStatut() == StatutPv.DELIBERE
                && pv.getRevisionNotes() <= pv.getRevisionDeliberee()) {

            throw new IllegalStateException(
                    "Impossible de re-deliberer : aucune modification des notes."
            );
        }

        // 4. Supprimer les anciennes anomalies du PV.
        anomalieRepository.deleteByPvId(pvId);

        // 5. Calculer les resultats de toutes les lignes.
        for (LignePv ligne : pv.getLignes()) {
            delibererLigne(ligne);
        }

        // 6. Marquer le PV comme delibere.
        pv.marquerDelibere();

        pvRepository.save(pv);
    }

    /**
     * Calcule les moyennes et la decision d'un etudiant.
     */
    private void delibererLigne(LignePv ligne) {

        Map<String, List<Note>> notesModules = new TreeMap<>();
        Map<String, List<Note>> notesElements = new TreeMap<>();

        Map<String, ElementReferentiel> modules = new HashMap<>();
        Map<String, ElementReferentiel> elements = new HashMap<>();

        // 1. Classer les notes selon le referentiel.
        for (Note note : ligne.getNotes()) {

            ElementReferentiel element =
                    referentiel.trouver(note.getElementCode())
                            .orElseThrow(() -> new IllegalStateException(
                                    "Element absent du referentiel : "
                                            + note.getElementCode()
                            ));

            if (note.getValeur() == null) {
                throw new IllegalStateException(
                        "Note manquante pour l'etudiant "
                                + ligne.getEtudiantNumero()
                                + ", element " + note.getElementCode()
                );
            }

            if (element.estModule()) {

                notesModules
                        .computeIfAbsent(element.code(), k -> new ArrayList<>())
                        .add(note);

                modules.put(element.code(), element);

            } else {

                String codeModule = element.codeModule();

                if (codeModule == null) {
                    throw new IllegalStateException(
                            "Element sans module : " + element.code()
                    );
                }

                notesElements
                        .computeIfAbsent(codeModule, k -> new ArrayList<>())
                        .add(note);

                elements.put(element.code(), element);

                ElementReferentiel module =
                        referentiel.trouver(codeModule)
                                .orElseThrow(() -> new IllegalStateException(
                                        "Module absent du referentiel : "
                                                + codeModule
                                ));

                if (!module.estModule()) {
                    throw new IllegalStateException(
                            codeModule + " n'est pas un module."
                    );
                }

                modules.put(codeModule, module);
            }
        }

        // 2. Calculer la moyenne de chaque module.
        List<CalculModule> calculs = new ArrayList<>();

        for (String codeModule : modules.keySet()) {

            List<Note> notesEnfants =
                    notesElements.getOrDefault(codeModule, List.of());

            BigDecimal moyenneModule;

            if (!notesEnfants.isEmpty()) {

                // LTC2 : utiliser obligatoirement Francais et Anglais.
                if (MODULE_LTC2.equals(codeModule)) {

                    Set<String> codesPresents = new HashSet<>();

                    for (Note note : notesEnfants) {
                        codesPresents.add(note.getElementCode());
                    }

                    if (!codesPresents.containsAll(ELEMENTS_LTC2)) {
                        throw new IllegalStateException(
                                "LTC2 necessite les notes de Francais "
                                        + "et d'Anglais pour l'etudiant "
                                        + ligne.getEtudiantNumero()
                        );
                    }

                    // Ne prendre que Francais et Anglais.
                    notesEnfants = notesEnfants.stream()
                            .filter(n ->
                                    ELEMENTS_LTC2.contains(n.getElementCode()))
                            .toList();
                }

                moyenneModule = moyennePonderee(
                        notesEnfants,
                        note -> elements.get(note.getElementCode()).coefficient()
                );

            } else {

                // Aucun element enfant : utiliser la note directe du module.
                List<Note> notesDirectes =
                        notesModules.getOrDefault(codeModule, List.of());

                if (notesDirectes.size() != 1) {
                    throw new IllegalStateException(
                            "Une note directe unique est necessaire pour "
                                    + codeModule
                    );
                }

                moyenneModule = notesDirectes.get(0).getValeur();
            }

            BigDecimal coefficientModule =
                    modules.get(codeModule).coefficient();

            verifierCoefficient(coefficientModule, codeModule);

            calculs.add(new CalculModule(
                    codeModule,
                    moyenneModule,
                    coefficientModule
            ));
        }

        if (calculs.isEmpty()) {
            throw new IllegalStateException(
                    "Aucune note exploitable pour l'etudiant "
                            + ligne.getEtudiantNumero()
            );
        }

        // 3. Calculer la moyenne generale ponderee du semestre.
        BigDecimal moyenneSemestre = moyennePondereeModules(calculs);

        // 4. Supprimer les anciens resultats des modules.
        ligne.supprimerResultatsModules();

        entityManager.flush();

        // 5. Calculer et enregistrer les nouveaux resultats des modules.
        List<ResultatModule> resultats = new ArrayList<>();

        for (CalculModule calcul : calculs) {

            ResultatModule resultat = moteur.calculerResultat(
                    calcul.codeModule(),
                    calcul.moyenne(),
                    moyenneSemestre
            );

            resultats.add(resultat);

            ligne.ajouterResultatModule(
                    resultat.codeModule(),
                    resultat.moyenne(),
                    calcul.coefficient(),
                    resultat.decision().name()
            );
        }

        entityManager.flush();

        // 6. Determiner la decision globale de l'etudiant.
        ResultatModule.Decision decisionGlobale =
                determinerDecisionGlobale(resultats);

        // 7. Enregistrer la moyenne et la decision.
        ligne.enregistrerDeliberation(
                moyenneSemestre,
                decisionGlobale.name()
        );

        // 8. Detecter les incoherences entre Digit Round et P3.
        detecterAnomaliesLigne(ligne);
    }

    /**
     * Detecte les incoherences entre les resultats Digit Round et P3.
     */
    private void detecterAnomaliesLigne(LignePv ligne) {

        BigDecimal seuilEliminatoire =
                eniadProperties.getDeliberation().getSeuilEliminatoire();

        // 1. Detecter les anomalies ELIMINATOIRE_VALIDE.
        for (ResultatModuleEntity resultatModule :
                ligne.getResultatsModules()) {

            if (!"ELIMINATOIRE".equals(resultatModule.getDecision())) {
                continue;
            }

            for (Note note : ligne.getNotes()) {

                ElementReferentiel element =
                        referentiel.trouver(note.getElementCode())
                                .orElseThrow(() -> new IllegalStateException(
                                        "Element absent du referentiel : "
                                                + note.getElementCode()
                                ));

                String codeModule = element.estModule()
                        ? element.code()
                        : element.codeModule();

                if (!resultatModule.getModuleCode().equals(codeModule)) {
                    continue;
                }

                String resultatSource = note.getResultatSource();

                if (resultatSource == null
                        || !"V".equalsIgnoreCase(resultatSource.trim())) {
                    continue;
                }

                if (note.getValeur() == null
                        || note.getValeur().compareTo(seuilEliminatoire) >= 0) {
                    continue;
                }

                String message =
                        "Digit Round indique VALIDE pour l'element "
                                + note.getElementCode()
                                + " avec une note de " + note.getValeur()
                                + "/20, inferieure au seuil eliminatoire "
                                + seuilEliminatoire
                                + ". Le module "
                                + resultatModule.getModuleCode()
                                + " est ELIMINATOIRE selon le calcul P3.";

                anomalieRepository.save(new AnomalieDeliberation(
                        ligne.getPv(),
                        ligne,
                        resultatModule,
                        note,
                        CODE_ANOMALIE,
                        message
                ));
            }
        }

        // 2. Comparer la moyenne semestrielle source et celle de P3.
        BigDecimal moyenneSource = ligne.getNoteSemestreSource();
        BigDecimal moyenneCalculee = ligne.getMoyenneRecalculee();

        if (moyenneSource != null && moyenneCalculee != null) {

            BigDecimal ecart = moyenneSource
                    .subtract(moyenneCalculee)
                    .abs();

            if (ecart.compareTo(TOLERANCE_MOYENNE) > 0) {

                String message =
                        "Moyenne semestrielle incoherente : Digit Round = "
                                + moyenneSource
                                + ", moyenne recalculee par P3 = "
                                + moyenneCalculee
                                + ", ecart = " + ecart + ".";

                anomalieRepository.save(new AnomalieDeliberation(
                        ligne.getPv(),
                        ligne,
                        CODE_ANOMALIE_MOYENNE,
                        message
                ));
            }
        }

        // 3. Comparer le resultat semestriel source et celui de P3.
        String resultatSourceSemestre = ligne.getResultatSource();
        String resultatCalculeSemestre = ligne.getResultatCalcule();

        if (resultatSourceSemestre != null
                && resultatCalculeSemestre != null
                && !resultatSemestreCompatible(
                        resultatSourceSemestre,
                        resultatCalculeSemestre
                )) {

            String message =
                    "Resultat semestriel incoherent : Digit Round indique "
                            + resultatSourceSemestre
                            + ", alors que P3 calcule "
                            + resultatCalculeSemestre
                            + ".";

            anomalieRepository.save(new AnomalieDeliberation(
                    ligne.getPv(),
                    ligne,
                    CODE_ANOMALIE_RESULTAT,
                    message
            ));
        }
    }

    /**
     * Verifie si le resultat semestriel Digit Round
     * est compatible avec la decision globale de P3.
     *
     * Correspondances provisoires :
     * V  : VALIDE ou COMPENSE.
     * NV : NON_VALIDE ou ELIMINATOIRE.
     *
     * RAT, NCR, ABS et VAR ne sont pas compares
     * tant que leurs regles metier ne sont pas confirmees.
     */
    private boolean resultatSemestreCompatible(
            String resultatSource,
            String resultatCalcule) {

        String source = resultatSource.trim().toUpperCase();
        String calcule = resultatCalcule.trim().toUpperCase();

        return switch (source) {

            case "V" ->
                    "VALIDE".equals(calcule)
                            || "COMPENSE".equals(calcule);

            case "NV" ->
                    "NON_VALIDE".equals(calcule)
                            || "ELIMINATOIRE".equals(calcule);

            case "RAT", "NCR", "ABS", "VAR" -> true;

            // Un code inconnu ne genere pas automatiquement d'anomalie.
            default -> true;
        };
    }

    /**
     * Moyenne ponderee des notes d'un module.
     */
    private BigDecimal moyennePonderee(
            List<Note> notes,
            java.util.function.Function<Note, BigDecimal> coefficientExtractor) {

        BigDecimal totalPoints = BigDecimal.ZERO;
        BigDecimal totalCoefficients = BigDecimal.ZERO;

        for (Note note : notes) {

            BigDecimal coefficient = coefficientExtractor.apply(note);

            verifierCoefficient(coefficient, note.getElementCode());

            totalPoints = totalPoints.add(
                    note.getValeur().multiply(coefficient)
            );

            totalCoefficients = totalCoefficients.add(coefficient);
        }

        return diviser(totalPoints, totalCoefficients);
    }

    /**
     * Moyenne ponderee des modules du semestre.
     */
    private BigDecimal moyennePondereeModules(List<CalculModule> modules) {

        BigDecimal totalPoints = BigDecimal.ZERO;
        BigDecimal totalCoefficients = BigDecimal.ZERO;

        for (CalculModule module : modules) {

            totalPoints = totalPoints.add(
                    module.moyenne().multiply(module.coefficient())
            );

            totalCoefficients = totalCoefficients.add(module.coefficient());
        }

        return diviser(totalPoints, totalCoefficients);
    }

    private BigDecimal diviser(
            BigDecimal total,
            BigDecimal totalCoefficients) {

        if (totalCoefficients.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "La somme des coefficients doit etre positive."
            );
        }

        return total.divide(
                totalCoefficients,
                2,
                RoundingMode.HALF_UP
        );
    }

    private void verifierCoefficient(
            BigDecimal coefficient,
            String code) {

        if (coefficient == null
                || coefficient.compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "Coefficient absent ou invalide pour " + code
            );
        }
    }

    /**
     * Decision globale :
     * ELIMINATOIRE prioritaire, puis NON_VALIDE,
     * puis COMPENSE, sinon VALIDE.
     */
    private ResultatModule.Decision determinerDecisionGlobale(
            List<ResultatModule> resultats) {

        if (resultats.stream().anyMatch(
                r -> r.decision() == ResultatModule.Decision.ELIMINATOIRE)) {
            return ResultatModule.Decision.ELIMINATOIRE;
        }

        if (resultats.stream().anyMatch(
                r -> r.decision() == ResultatModule.Decision.NON_VALIDE)) {
            return ResultatModule.Decision.NON_VALIDE;
        }

        if (resultats.stream().anyMatch(
                r -> r.decision() == ResultatModule.Decision.COMPENSE)) {
            return ResultatModule.Decision.COMPENSE;
        }

        return ResultatModule.Decision.VALIDE;
    }

    private record CalculModule(
            String codeModule,
            BigDecimal moyenne,
            BigDecimal coefficient) {
    }
}
