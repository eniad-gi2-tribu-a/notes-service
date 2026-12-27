
package com.eniad.notes.pv.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DecisionJuryRequest(

        @NotBlank(message = "Le code etudiant est obligatoire.")
        @Size(max = 20)
        String codeEtudiant,

        @Size(max = 30)
        String codeModule,

        @NotBlank(message = "La decision est obligatoire.")
        String decision,

        @NotBlank(message = "Le motif est obligatoire.")
        String motif

) {}
