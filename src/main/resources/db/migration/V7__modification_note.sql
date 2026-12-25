CREATE TABLE modification_note (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    event_id            UUID UNIQUE,
    note_id             BIGINT NOT NULL REFERENCES note(id),
    pv_id               BIGINT REFERENCES proces_verbal(id),

    annee_universitaire VARCHAR(9),
    semestre            VARCHAR(30),
    numero              VARCHAR(30),
    element_code        VARCHAR(30),

    ancienne_note       NUMERIC(5, 2) NOT NULL
                        CHECK (ancienne_note BETWEEN 0 AND 20),
    nouvelle_note       NUMERIC(5, 2) NOT NULL
                        CHECK (nouvelle_note BETWEEN 0 AND 20),

    origine             VARCHAR(50),
    reclamation_id      BIGINT,
    auteur              VARCHAR(255),
    motif               VARCHAR(1000),

    resultat_module     VARCHAR(30),
    moyenne_semestre    NUMERIC(5, 2),
    semestre_valide     BOOLEAN,

    occurred_at         TIMESTAMPTZ,
    date_enregistrement TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX ix_modification_note_note_id
    ON modification_note(note_id);

CREATE INDEX ix_modification_note_pv_id
    ON modification_note(pv_id);

CREATE INDEX ix_modification_note_date
    ON modification_note(date_enregistrement DESC);