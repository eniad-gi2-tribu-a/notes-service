
package com.eniad.notes.pv.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.eniad.notes.pv.domain.ProcesVerbal;

public interface ProcesVerbalRepository extends JpaRepository<ProcesVerbal, Long> {

    /** Le PV identifie par sa cle metier, s'il existe. */
    Optional<ProcesVerbal> findByObjetElpAndAnneeUniversitaireAndSessionAndNumeroPv(
            String objetElp, String anneeUniversitaire, short session, String numeroPv);

    Optional<ProcesVerbal> findByImportId(Long importId);

    /**
     * Recupere un PV avec ses lignes.
     * Les notes seront chargees separement par Hibernate.
     */
    @EntityGraph(attributePaths = {"lignes"})
    Optional<ProcesVerbal> findAvecLignesEtNotesById(Long id);

    /**
     * Recupere un PV avec ses lignes.
     */
    @EntityGraph(attributePaths = {"lignes"})
    Optional<ProcesVerbal> findAvecLignesById(Long id);

}
