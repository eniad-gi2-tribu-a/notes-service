package com.eniad.notes.pv.dto;

import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.domain.SourcePv;
import com.eniad.notes.pv.domain.StatutPv;

import java.time.LocalDate;

/** Schema PvResume du contrat. */
public record PvResume(
        Long id,
        String anneeUniversitaire,
        String filiereCode,
        String semestreCode,
        String objetElp,
        int session,
        String numeroPv,
        LocalDate dateEdition,
        SourcePv source,
        StatutPv statut,
        LocalDate dateLimiteReclamation,
        boolean verrouille) {

    public static PvResume of(ProcesVerbal pv) {
        return new PvResume(pv.getId(), pv.getAnneeUniversitaire(), pv.getFiliereCode(), pv.getSemestreCode(),
                pv.getObjetElp(), pv.getSession(), pv.getNumeroPv(), pv.getDateEdition(), pv.getSource(),
                pv.getStatut(), pv.getDateLimiteReclamation(), pv.isVerrouille());
    }
}
