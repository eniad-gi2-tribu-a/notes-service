package com.eniad.notes.imports.domain;

/** Anomalies du tableau F17, chacune avec sa gravite. */
public enum CodeAnomalie {
    NUMERO_DUPLIQUE(Gravite.BLOQUANT),
    ETUDIANT_INCONNU(Gravite.BLOQUANT),
    ELEMENT_INCONNU(Gravite.BLOQUANT),
    NOTE_INVALIDE(Gravite.BLOQUANT),
    PV_DEJA_IMPORTE(Gravite.BLOQUANT),
    ELIMINATOIRE_VALIDE(Gravite.A_VERIFIER),
    MOYENNE_INCOHERENTE(Gravite.A_VERIFIER),
    ENTETE_INATTENDU(Gravite.A_VERIFIER),
    ENCODAGE_DEGRADE(Gravite.CORRIGE),
    ESPACES_SUPERFLUS(Gravite.CORRIGE);

    private final Gravite gravite;

    CodeAnomalie(Gravite gravite) {
        this.gravite = gravite;
    }

    public Gravite gravite() {
        return gravite;
    }
}
