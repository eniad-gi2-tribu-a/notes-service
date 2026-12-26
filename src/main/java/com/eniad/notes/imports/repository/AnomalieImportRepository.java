package com.eniad.notes.imports.repository;

import com.eniad.notes.imports.domain.AnomalieImport;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.Gravite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AnomalieImportRepository extends JpaRepository<AnomalieImport, Long> {

    /** Anomalies de fichier d'abord (ligne nulle), puis par ligne. */
    @Query("""
            select a from AnomalieImport a
            where a.importPv.id = :importId
            order by a.ligneFichier asc nulls first, a.id asc
            """)
    List<AnomalieImport> findRapport(Long importId);

    @Query("""
            select new com.eniad.notes.imports.repository.CompteParGravite(a.gravite, count(a))
            from AnomalieImport a
            where a.importPv.id = :importId
            group by a.gravite
            """)
    List<CompteParGravite> compterParGravite(Long importId);

    /** Vrai s'il reste une anomalie de cette gravite non resolue (validation refusee si BLOQUANT). */
    boolean existsByImportPvIdAndGraviteAndResolueFalse(Long importId, Gravite gravite);

    long countByImportPvIdAndGraviteAndResolueFalse(Long importId, Gravite gravite);

    List<AnomalieImport> findByImportPvIdAndCodeAndResolueFalse(Long importId, CodeAnomalie code);

    /** Supprime les anomalies d'un code avant de les recalculer (ex. apres un rattachement). */
    @Modifying(flushAutomatically = true)
    @Query("delete from AnomalieImport a where a.importPv.id = :importId and a.code in :codes")
    int supprimerParCodes(Long importId, List<CodeAnomalie> codes);
}
