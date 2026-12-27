package com.eniad.notes.redoublant.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackages = "com.eniad.notes.redoublant")
public class RedoublantExceptionHandler {

    @ExceptionHandler(PvNonDefinitifException.class)
    public ProblemDetail handlePvNonDefinitif(PvNonDefinitifException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, ex.getMessage());
        pd.setTitle("PV non définitif");
        pd.setProperty("anneeUniversitaire", ex.getAnneeUniversitaire());
        pd.setProperty("filiereCode", ex.getFiliereCode());
        return pd;
    }

    @ExceptionHandler(PvNonDelibereException.class)
    public ProblemDetail handlePvNonDelibere(PvNonDelibereException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, ex.getMessage());
        pd.setTitle("PV non délibéré");
        pd.setProperty("anneeUniversitaire", ex.getAnneeUniversitaire());
        pd.setProperty("filiereCode", ex.getFiliereCode());
        pd.setProperty("etudiantNumero", ex.getEtudiantNumero());
        pd.setProperty("semestreCode", ex.getSemestreCode());
        return pd;
    }

    @ExceptionHandler(ArretDejaEffectueException.class)
    public ProblemDetail handleArretDejaEffectue(ArretDejaEffectueException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, ex.getMessage());
        pd.setTitle("Arrêt déjà effectué");
        pd.setProperty("anneeUniversitaire", ex.getAnneeUniversitaire());
        pd.setProperty("filiereCode", ex.getFiliereCode());
        return pd;
    }

    @ExceptionHandler(AucunPvException.class)
    public ProblemDetail handleAucunPv(AucunPvException ex) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND, ex.getMessage());
        pd.setTitle("Aucun PV trouvé");
        pd.setProperty("anneeUniversitaire", ex.getAnneeUniversitaire());
        pd.setProperty("filiereCode", ex.getFiliereCode());
        return pd;
    }
}