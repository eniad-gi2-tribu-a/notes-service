package com.eniad.notes.redoublant.repository;

import com.eniad.notes.redoublant.domain.ArretRedoublants;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ArretRedoublantsRepository extends JpaRepository<ArretRedoublants, Long> {

    Optional<ArretRedoublants> findByAnneeUniversitaireAndFiliereCode(
            String anneeUniversitaire, String filiereCode);

    boolean existsByAnneeUniversitaireAndFiliereCode(
            String anneeUniversitaire, String filiereCode);
}