package com.eniad.notes.redoublant.dto;

import java.util.List;

public record RedoublantDto(
        String numeroEtudiant,
        String nom,
        String prenom,
        String anneeUniversitaire,
        String filiereCode,
        List<ModuleARepasseDto> modulesARepasse
) {}