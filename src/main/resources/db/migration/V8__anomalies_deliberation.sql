-- Anomalies detectees apres la deliberation P3.

CREATE TABLE anomalie_deliberation (
    id                  BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pv_id               BIGINT NOT NULL REFERENCES proces_verbal(id) ON DELETE CASCADE,
    ligne_id            BIGINT NOT NULL REFERENCES ligne_pv(id) ON DELETE CASCADE,
    resultat_module_id  BIGINT NOT NULL REFERENCES resultat_module(id) ON DELETE CASCADE,
    note_id             BIGINT NOT NULL REFERENCES note(id) ON DELETE CASCADE,
    code                VARCHAR(40) NOT NULL,
    gravite             VARCHAR(20) NOT NULL DEFAULT 'A_VERIFIER',
    message             VARCHAR(1000) NOT NULL,
    resolue             BOOLEAN NOT NULL DEFAULT FALSE,
    date_detection      TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_anomalie_deliberation
        UNIQUE (resultat_module_id, note_id, code)
);

CREATE INDEX ix_anomalie_deliberation_pv
    ON anomalie_deliberation(pv_id);

CREATE INDEX ix_anomalie_deliberation_ligne
    ON anomalie_deliberation(ligne_id);

CREATE INDEX ix_anomalie_deliberation_module
    ON anomalie_deliberation(resultat_module_id);