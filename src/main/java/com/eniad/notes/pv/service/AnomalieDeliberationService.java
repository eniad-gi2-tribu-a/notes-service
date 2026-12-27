
package com.eniad.notes.pv.service;

import com.eniad.notes.pv.domain.AnomalieDeliberation;
import com.eniad.notes.pv.dto.AnomalieDeliberationDto;
import com.eniad.notes.pv.exception.PvNotFoundException;
import com.eniad.notes.pv.repository.AnomalieDeliberationRepository;
import com.eniad.notes.pv.repository.ProcesVerbalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AnomalieDeliberationService {

    private final AnomalieDeliberationRepository anomalieRepository;
    private final ProcesVerbalRepository pvRepository;

    public AnomalieDeliberationService(
            AnomalieDeliberationRepository anomalieRepository,
            ProcesVerbalRepository pvRepository) {
        this.anomalieRepository = anomalieRepository;
        this.pvRepository = pvRepository;
    }

    public List<AnomalieDeliberationDto> recupererParPv(Long pvId) {

        if (!pvRepository.existsById(pvId)) {
            throw new PvNotFoundException(pvId);
        }

        return anomalieRepository
                .findByPvIdOrderByDateDetectionDesc(pvId)
                .stream()
                .map(this::convertirEnDto)
                .toList();
    }

    private AnomalieDeliberationDto convertirEnDto(
            AnomalieDeliberation anomalie) {

        String moduleCode = anomalie.getResultatModule() != null
                ? anomalie.getResultatModule().getModuleCode()
                : null;

        String elementCode = anomalie.getNote() != null
                ? anomalie.getNote().getElementCode()
                : null;

        var valeurNote = anomalie.getNote() != null
                ? anomalie.getNote().getValeur()
                : null;

        return new AnomalieDeliberationDto(
                anomalie.getId(),
                anomalie.getLigne().getEtudiantNumero(),
                moduleCode,
                elementCode,
                valeurNote,
                anomalie.getCode(),
                anomalie.getGravite(),
                anomalie.getMessage(),
                anomalie.isResolue(),
                anomalie.getDateDetection()
        );
    }
}
