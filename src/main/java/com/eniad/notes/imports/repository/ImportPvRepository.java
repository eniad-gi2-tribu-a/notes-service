package com.eniad.notes.imports.repository;

import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.StatutImport;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ImportPvRepository extends JpaRepository<ImportPv, Long> {

    /** PV_DEJA_IMPORTE : le meme fichier existe dans un autre import non annule. */
    boolean existsBySha256AndStatutNotAndIdNot(String sha256, StatutImport statut, Long id);
}
