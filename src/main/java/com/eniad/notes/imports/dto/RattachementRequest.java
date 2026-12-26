package com.eniad.notes.imports.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Schema RattachementRequest du contrat : rattacher des lignes du fichier a des numeros d'etudiants. */
public record RattachementRequest(@NotEmpty List<@Valid @NotNull Rattachement> rattachements) {

    public record Rattachement(
            @NotNull @Positive Integer ligneFichier,
            @NotBlank @Size(max = 20) String etudiantNumero) {
    }
}
