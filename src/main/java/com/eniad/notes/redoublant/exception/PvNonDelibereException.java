package com.eniad.notes.redoublant.exception;

public class PvNonDelibereException extends RuntimeException {

    private final String anneeUniversitaire;
    private final String filiereCode;
    private final String etudiantNumero;
    private final String semestreCode;

    public PvNonDelibereException(
            String anneeUniversitaire,
            String filiereCode,
            String etudiantNumero,
            String semestreCode
    ) {
        super("Résultat non délibéré pour l'étudiant " + etudiantNumero
                + " au semestre " + semestreCode
                + " (" + anneeUniversitaire + " / " + filiereCode + ")");
        this.anneeUniversitaire = anneeUniversitaire;
        this.filiereCode = filiereCode;
        this.etudiantNumero = etudiantNumero;
        this.semestreCode = semestreCode;
    }

    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public String getFiliereCode() { return filiereCode; }
    public String getEtudiantNumero() { return etudiantNumero; }
    public String getSemestreCode() { return semestreCode; }
}