
package com.eniad.notes.pv.repository;

import com.eniad.notes.pv.domain.ProcesVerbal;

import feign.Param;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;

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

    //Redoublant need
    List<ProcesVerbal> findByAnneeUniversitaireAndFiliereCode(
            String anneeUniversitaire, String filiereCode);

    
    @Query("""
    	    SELECT DISTINCT pv FROM ProcesVerbal pv
    	    LEFT JOIN FETCH pv.lignes
    	    WHERE pv.anneeUniversitaire = :annee
    	      AND pv.filiereCode = :filiere
    	    """)
    	List<ProcesVerbal> findAvecLignesEtResultatsByAnneeAndFiliere(
    	        @Param("annee") String annee,
    	        @Param("filiere") String filiere);
}
