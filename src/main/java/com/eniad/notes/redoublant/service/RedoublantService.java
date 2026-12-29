package com.eniad.notes.redoublant.service;

import com.eniad.notes.integration.kafka.producer.RedoublantEventPublisher;
import com.eniad.notes.pv.domain.LignePv;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.domain.ResultatModuleEntity;
import com.eniad.notes.pv.domain.StatutPv;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import com.eniad.notes.redoublant.domain.ArretRedoublants;
import com.eniad.notes.redoublant.dto.ArretResultDto;
import com.eniad.notes.redoublant.dto.ModuleARepasseDto;
import com.eniad.notes.redoublant.dto.RedoublantDto;
import com.eniad.notes.redoublant.dto.RedoublantsArretesEvent;
import com.eniad.notes.redoublant.exception.ArretDejaEffectueException;
import com.eniad.notes.redoublant.exception.AucunPvException;
import com.eniad.notes.redoublant.exception.PvNonDefinitifException;
import com.eniad.notes.redoublant.exception.PvNonDelibereException;
import com.eniad.notes.redoublant.repository.ArretRedoublantsRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RedoublantService {

    private static final Set<String> RESULTATS_VALIDES = Set.of("VALIDE", "COMPENSE");
    private static final Set<String> RESULTATS_A_REPASSER = Set.of("NON_VALIDE", "ELIMINATOIRE");

    private final ProcesVerbalRepository pvRepository;
    private final ArretRedoublantsRepository arretRepository;
    private final RedoublantEventPublisher eventPublisher;

    public RedoublantService(
            ProcesVerbalRepository pvRepository,
            ArretRedoublantsRepository arretRepository,
            RedoublantEventPublisher eventPublisher
    ) {
        this.pvRepository = pvRepository;
        this.arretRepository = arretRepository;
        this.eventPublisher = eventPublisher;
    }

    
    @Transactional(readOnly = true)
    public List<RedoublantDto> consulter(String annee, String filiere) {

        List<ProcesVerbal> pvs = pvRepository
                .findAvecLignesEtResultatsByAnneeAndFiliere(annee, filiere);

        if (pvs.isEmpty()) {
            return List.of();
        }

        
        Map<String, List<LignePv>> lignesParEtudiant = new LinkedHashMap<>();
        for (ProcesVerbal pv : pvs) {
            for (LignePv ligne : pv.getLignes()) {
                lignesParEtudiant
                        .computeIfAbsent(ligne.getEtudiantNumero(), k -> new ArrayList<>())
                        .add(ligne);
            }
        }

        List<RedoublantDto> redoublants = new ArrayList<>();

        for (Map.Entry<String, List<LignePv>> entry : lignesParEtudiant.entrySet()) {

            String etudiantNumero = entry.getKey();
            List<LignePv> lignes = entry.getValue();

            
            LignePv ligneS1 = choisirLigneSemestre(lignes, "S1");
            LignePv ligneS2 = choisirLigneSemestre(lignes, "S2");

            boolean s1Valide = estValide(ligneS1, annee, filiere, etudiantNumero, "S1");
            boolean s2Valide = estValide(ligneS2, annee, filiere, etudiantNumero, "S2");

            boolean anneeValidee = s1Valide && s2Valide;

            if (anneeValidee) {
                continue; 
            }

            
            List<ModuleARepasseDto> modulesARepasse = new ArrayList<>();
            ajouterModulesARepasser(modulesARepasse, ligneS1, "S1");
            ajouterModulesARepasser(modulesARepasse, ligneS2, "S2");

            
            LignePv reference = ligneS1 != null ? ligneS1 : ligneS2;

            redoublants.add(new RedoublantDto(
                    etudiantNumero,
                    reference != null ? reference.getNomLu() : null,
                    reference != null ? reference.getPrenomLu() : null,
                    annee,
                    filiere,
                    modulesARepasse
            ));
        }

        
        redoublants.sort(Comparator.comparing(RedoublantDto::numeroEtudiant));
        return redoublants;
    }

    
    
    private LignePv choisirLigneSemestre(List<LignePv> lignes, String semestreCode) {
        LignePv session2 = null;
        LignePv session1 = null;

        for (LignePv ligne : lignes) {
            ProcesVerbal pv = ligne.getPv();
            if (pv == null || pv.getSemestreCode() == null) continue;
            if (!semestreCode.equalsIgnoreCase(pv.getSemestreCode())) continue;

            if (pv.getSession() == 2) {
                session2 = ligne;
            } else if (pv.getSession() == 1) {
                session1 = ligne;
            }
        }
        return session2 != null ? session2 : session1;
    }

    
    private boolean estValide(
            LignePv ligne,
            String annee,
            String filiere,
            String etudiantNumero,
            String semestreCode
    ) {
        if (ligne == null) {
            return false;
        }
        String resultat = ligne.getResultatCalcule();
        if (resultat == null) {
            throw new PvNonDelibereException(annee, filiere, etudiantNumero, semestreCode);
        }
        return RESULTATS_VALIDES.contains(resultat.toUpperCase());
    }

    
    private void ajouterModulesARepasser(
            List<ModuleARepasseDto> cible,
            LignePv ligne,
            String semestreCode
    ) {
        if (ligne == null) return;

        for (ResultatModuleEntity rm : ligne.getResultatsModules()) {
            String decision = rm.getDecision();
            if (decision != null && RESULTATS_A_REPASSER.contains(decision.toUpperCase())) {
                cible.add(new ModuleARepasseDto(
                        rm.getModuleCode(),
                        semestreCode,
                        rm.getMoyenne(),
                        decision
                ));
            }
        }
    }
    
    
    @Transactional
    public ArretResultDto arreterListe(String annee, String filiere, String auteur) {

        List<ProcesVerbal> pvs = pvRepository
                .findByAnneeUniversitaireAndFiliereCode(annee, filiere);

        if (pvs.isEmpty()) {
            throw new AucunPvException(annee, filiere);
        }

        
        boolean tousDefinitifs = pvs.stream()
                .allMatch(pv -> pv.getStatut() == StatutPv.DEFINITIF);

        if (!tousDefinitifs) {
            throw new PvNonDefinitifException(annee, filiere);
        }

       
        if (arretRepository.existsByAnneeUniversitaireAndFiliereCode(annee, filiere)) {
            throw new ArretDejaEffectueException(annee, filiere);
        }

        
        List<RedoublantDto> redoublants = consulter(annee, filiere);

        Instant maintenant = Instant.now();

        arretRepository.save(new ArretRedoublants(
                annee, filiere, maintenant, auteur, redoublants.size()
        ));

        eventPublisher.publier(new RedoublantsArretesEvent(
                annee, filiere, maintenant, auteur, redoublants
        ));

        return new ArretResultDto(
                annee, filiere, maintenant, auteur, redoublants.size()
        );
    }
    
}