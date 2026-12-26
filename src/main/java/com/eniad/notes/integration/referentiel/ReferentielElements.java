package com.eniad.notes.integration.referentiel;

import java.util.Optional;

/** Acces aux elements du referentiel-service. */
public interface ReferentielElements {

    /** @return l'element, ou vide si le code est absent du referentiel */
    Optional<ElementReferentiel> trouver(String code);
}
