package com.eniad.notes.redoublant.exception;

public class PvNonDefinitifException extends RuntimeException {

    private final String anneeUniversitaire;
    private final String filiereCode;

    public PvNonDefinitifException(String anneeUniversitaire, String filiereCode) {
        super("Au moins un PV n'est pas au statut DEFINITIF pour "
                + anneeUniversitaire + " / " + filiereCode);
        this.anneeUniversitaire = anneeUniversitaire;
        this.filiereCode = filiereCode;
    }

    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public String getFiliereCode() { return filiereCode; }
}