package com.eniad.notes.note.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public class ModificationNoteRequest {

    @NotNull
    private Long pvId;
    private String anneeUniversitaire;
    private String semestre;
    private String numero;
    private String elementCode;
    private BigDecimal ancienneNote;

    @NotNull
    @DecimalMin("0.0")
    @DecimalMax("20.0")
    private BigDecimal nouvelleNote;

    private String origine;
    private Long reclamationId;

    @NotBlank
    private String auteur;

    @NotBlank
    private String motif;

   
    public Long getPvId() { return pvId; }
    public void setPvId(Long pvId) { this.pvId = pvId; }

    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public void setAnneeUniversitaire(String anneeUniversitaire) { this.anneeUniversitaire = anneeUniversitaire; }

    public String getSemestre() { return semestre; }
    public void setSemestre(String semestre) { this.semestre = semestre; }

    public String getNumero() { return numero; }
    public void setNumero(String numero) { this.numero = numero; }

    public String getElementCode() { return elementCode; }
    public void setElementCode(String elementCode) { this.elementCode = elementCode; }

    public BigDecimal getAncienneNote() { return ancienneNote; }
    public void setAncienneNote(BigDecimal ancienneNote) { this.ancienneNote = ancienneNote; }

    public BigDecimal getNouvelleNote() { return nouvelleNote; }
    public void setNouvelleNote(BigDecimal nouvelleNote) { this.nouvelleNote = nouvelleNote; }

    public String getOrigine() { return origine; }
    public void setOrigine(String origine) { this.origine = origine; }

    public Long getReclamationId() { return reclamationId; }
    public void setReclamationId(Long reclamationId) { this.reclamationId = reclamationId; }

    public String getAuteur() { return auteur; }
    public void setAuteur(String auteur) { this.auteur = auteur; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
} 
