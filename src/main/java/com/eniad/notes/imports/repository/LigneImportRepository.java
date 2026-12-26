package com.eniad.notes.imports.repository;

import com.eniad.notes.imports.domain.LigneImport;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface LigneImportRepository extends JpaRepository<LigneImport, Long> {

    /** Apercu pagine (GET /api/imports/{id}/lignes) ; les notes sont chargees par lots. */
    Page<LigneImport> findByImportPvIdOrderByLigneFichierAsc(Long importId, Pageable pageable);

    /** Toutes les lignes avec leurs notes, pour les controles et la validation. */
    @EntityGraph(attributePaths = "notes")
    List<LigneImport> findAllByImportPvIdOrderByLigneFichierAsc(Long importId);

    /** Lignes visees par une requete de rattachement. */
    List<LigneImport> findByImportPvIdAndLigneFichierIn(Long importId, Collection<Integer> lignesFichier);

    Optional<LigneImport> findByImportPvIdAndLigneFichier(Long importId, int ligneFichier);

    long countByImportPvId(Long importId);
}
