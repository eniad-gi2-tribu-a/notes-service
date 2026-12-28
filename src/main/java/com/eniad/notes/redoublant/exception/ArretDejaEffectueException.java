package com.eniad.notes.redoublant.exception;

public class ArretDejaEffectueException extends RuntimeException {

    private final String anneeUniversitaire;
    private final String filiereCode;

    public ArretDejaEffectueException(String anneeUniversitaire, String filiereCode) {
        super("L'arrêt de la liste des redoublants a déjà été effectué pour "
                + anneeUniversitaire + " / " + filiereCode);
        this.anneeUniversitaire = anneeUniversitaire;
        this.filiereCode = filiereCode;
    }

    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public String getFiliereCode() { return filiereCode; }
}