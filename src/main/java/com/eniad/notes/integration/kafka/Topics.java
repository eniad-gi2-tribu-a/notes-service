package com.eniad.notes.integration.kafka;

public final class Topics {

    private Topics() {}

    // Topics consumed by Notes-service
    public static final String ETUDIANT_ADMIS = "etudiant-admis";
    public static final String RECLAMATION_ACCEPTEE = "reclamation-acceptee";
    public static final String ANNEE_CLOTUREE = "annee-cloturee";

    // Topics produced by Notes-service
    public static final String RESULTATS_PUBLIES = "resultats-publies";
    public static final String NOTE_MODIFIEE = "note-modifiee";
    public static final String REDOUBLANTS_ARRETES = "redoublants-arretes";
}