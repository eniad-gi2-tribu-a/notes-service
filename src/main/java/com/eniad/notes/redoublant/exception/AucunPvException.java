package com.eniad.notes.redoublant.exception;

public class AucunPvException extends RuntimeException {

    private final String anneeUniversitaire;
    private final String filiereCode;

    public AucunPvException(String anneeUniversitaire, String filiereCode) {
        super("Aucun PV trouvé pour " + anneeUniversitaire + " / " + filiereCode);
        this.anneeUniversitaire = anneeUniversitaire;
        this.filiereCode = filiereCode;
    }

    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public String getFiliereCode() { return filiereCode; }
}