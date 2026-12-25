package com.eniad.notes.pv.service;

import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.eniad.notes.pv.exception.PvNotFoundException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PvService {

    private final ProcesVerbalRepository pvRepository;

    public PvService(ProcesVerbalRepository pvRepository) {
        this.pvRepository = pvRepository;
    }

    /**
     * Recupere un PV avec toutes ses lignes et les notes associees.
     */
    public ProcesVerbal recupererParId(Long id) {
        return pvRepository.findAvecLignesEtNotesById(id)
                .orElseThrow(() -> new PvNotFoundException(id));
    }

    /**
     * Recupere la liste de tous les PV.
     */
    public List<ProcesVerbal> recupererTous() {
        return pvRepository.findAll();
    }
}