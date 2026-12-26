package com.eniad.notes.imports.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Conflits detectes par la base au moment de l'ecriture, quand deux requetes agissent
 * en meme temps : meme import valide ou annule deux fois (@Version), ou meme PV cree
 * par deux imports (contrainte d'unicite).
 */
@RestControllerAdvice(assignableTypes = ImportController.class)
class ImportExceptionHandler {

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail modificationConcurrente(ObjectOptimisticLockingFailureException e) {
        return conflit("IMPORT_MODIFIE", "L'import a été modifié par une autre requête ; rechargez-le et réessayez");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail pvExistant(DataIntegrityViolationException e) {
        return conflit("PV_EXISTANT", "Le PV existe déjà ou ses données sont en conflit avec un PV existant");
    }

    private static ProblemDetail conflit(String code, String detail) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detail);
        probleme.setProperty("code", code);
        return probleme;
    }
}
