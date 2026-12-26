package com.eniad.notes.integration.referentiel;

import java.math.BigDecimal;

/**
 * Element pedagogique du referentiel (GET /api/referentiel/elements/{code}).
 *
 * @param codeModule pour un ELEMENT, le module qui le contient ; null pour un MODULE
 */
public record ElementReferentiel(String code, String libelle, Nature nature, String codeModule,
                                 BigDecimal coefficient) {

    public enum Nature {
        MODULE,
        ELEMENT
    }

    public boolean estModule() {
        return nature == Nature.MODULE;
    }
}
