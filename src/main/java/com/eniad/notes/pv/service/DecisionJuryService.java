
package com.eniad.notes.pv.service;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.eniad.notes.common.security.CurrentUser;
import com.eniad.notes.pv.domain.DecisionJury;
import com.eniad.notes.pv.domain.LignePv;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.domain.ResultatModuleEntity;
import com.eniad.notes.pv.domain.StatutPv;
import com.eniad.notes.pv.dto.DecisionJuryRequest;
import com.eniad.notes.pv.exception.PvNotFoundException;
import com.eniad.notes.pv.repository.DecisionJuryRepository;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;

@Service
public class DecisionJuryService {

    private static final String DECISION_AUTORISEE =
            "VALIDATION_EXCEPTIONNELLE";

    private final ProcesVerbalRepository pvRepository;
    private final DecisionJuryRepository decisionRepository;

    public DecisionJuryService(
            ProcesVerbalRepository pvRepository,
            DecisionJuryRepository decisionRepository) {

        this.pvRepository = pvRepository;
        this.decisionRepository = decisionRepository;
    }

    @Transactional
    public DecisionJury enregistrer(
            Long pvId,
            DecisionJuryRequest request,
            Jwt jwt) {

        // 1. Vérifier que le PV existe et charger ses lignes et modules.
        ProcesVerbal pv = pvRepository
        .findAvecLignesById(pvId)
        .orElseThrow(() -> new PvNotFoundException(pvId));

// Charger séparément les résultats des modules de chaque ligne.
for (LignePv ligne : pv.getLignes()) {
    ligne.getResultatsModules().size();
}

        // 2. Refuser les PV verrouillés.
        if (pv.isVerrouille()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ce PV est verrouille. Aucune decision ne peut etre ajoutee."
            );
        }

        // 3. Vérifier le statut du PV.
        if (pv.getStatut() != StatutPv.DELIBERE
                && pv.getStatut() != StatutPv.PUBLIE) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Les decisions du jury sont autorisees uniquement "
                            + "pour les PV DELIBERE ou PUBLIE."
            );
        }

        // 4. Vérifier la décision autorisée.
        String decision = request.decision().trim();

        if (!DECISION_AUTORISEE.equals(decision)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Decision non autorisee. Valeur attendue : "
                            + DECISION_AUTORISEE
            );
        }

        // 5. Retrouver l'étudiant dans le PV.
        String codeEtudiant = request.codeEtudiant().trim();

        LignePv ligne = pv.getLignes().stream()
                .filter(l -> l.getEtudiantNumero().equals(codeEtudiant))
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Etudiant introuvable dans ce PV : " + codeEtudiant
                ));

        // 6. Vérifier le module s'il est fourni.
        String codeModule = request.codeModule();

        if (codeModule != null && !codeModule.isBlank()) {

            codeModule = codeModule.trim();

            final String moduleRecherche = codeModule;

            boolean moduleExiste = ligne.getResultatsModules().stream()
                    .map(ResultatModuleEntity::getModuleCode)
                    .anyMatch(moduleRecherche::equals);

            if (!moduleExiste) {
                throw new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Module introuvable pour cet etudiant : "
                                + codeModule
                );
            }

        } else {
            codeModule = null;
        }

        // 7. Vérifier le motif.
        String motif = request.motif().trim();

        // 8. Récupérer l'auteur depuis le JWT.
        String auteur = CurrentUser.identifiant(jwt);

        // 9. Créer et enregistrer la décision du jury.
        DecisionJury decisionJury = new DecisionJury(
                pvId,
                codeEtudiant,
                codeModule,
                decision,
                motif,
                auteur
        );

        return decisionRepository.save(decisionJury);
    }
    @Transactional(readOnly = true)
    public List<DecisionJury> recupererParPv(Long pvId) {

        if (!pvRepository.existsById(pvId)) {
            throw new PvNotFoundException(pvId);
        }

        return decisionRepository.findByPvId(pvId);
    }

}
