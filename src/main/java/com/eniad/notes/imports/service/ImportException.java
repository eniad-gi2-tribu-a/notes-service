package com.eniad.notes.imports.service;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.ErrorResponseException;

/**
 * Erreur metier d'un import, rendue en Problem Details (RFC 9457) avec la propriete "code"
 * du contrat.
 */
public class ImportException extends ErrorResponseException {

    private final String code;

    public ImportException(HttpStatus status, String code, String detail) {
        super(status, probleme(status, code, detail), null);
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    private static ProblemDetail probleme(HttpStatus status, String code, String detail) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(status, detail);
        probleme.setProperty("code", code);
        return probleme;
    }
}
