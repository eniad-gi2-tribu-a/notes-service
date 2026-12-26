package com.eniad.notes.pv.repository;

import com.eniad.notes.pv.domain.ProcesVerbal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProcesVerbalRepository extends JpaRepository<ProcesVerbal, Long> {

    /** Le PV identifie par sa cle metier, s'il existe. */
    Optional<ProcesVerbal> findByObjetElpAndAnneeUniversitaireAndSessionAndNumeroPv(
            String objetElp, String anneeUniversitaire, short session, String numeroPv);

    Optional<ProcesVerbal> findByImportId(Long importId);
}
