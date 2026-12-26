
package com.eniad.notes.pv.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class PvExceptionHandler {

    @ExceptionHandler(PvNotFoundException.class)
    public ProblemDetail pvIntrouvable(PvNotFoundException e) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                e.getMessage()
        );

        probleme.setProperty("code", "PV_INTROUVABLE");

        return probleme;
    }
}
