
CREATE TABLE modification_note (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    event_id UUID UNIQUE,
    note_id BIGINT NOT NULL,
    pv_id BIGINT,

    annee_universitaire VARCHAR(9),
    semestre VARCHAR(30),
    numero VARCHAR(30),
    element_code VARCHAR(30),

    ancienne_note NUMERIC(5,2) NOT NULL,
    nouvelle_note NUMERIC(5,2) NOT NULL,

    origine VARCHAR(50),
    reclamation_id BIGINT,
    auteur VARCHAR(255),
    motif VARCHAR(1000),

    resultat_module VARCHAR(30),
    moyenne_semestre NUMERIC(5,2),
    semestre_valide BOOLEAN,

    occurred_at TIMESTAMP WITH TIME ZONE,
    date_enregistrement TIMESTAMP WITH TIME ZONE NOT NULL
        DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_modification_note_note
        FOREIGN KEY (note_id)
        REFERENCES note(id),

    CONSTRAINT fk_modification_note_pv
        FOREIGN KEY (pv_id)
        REFERENCES proces_verbal(id),

    CONSTRAINT chk_ancienne_note
        CHECK (ancienne_note BETWEEN 0 AND 20),

    CONSTRAINT chk_nouvelle_note
        CHECK (nouvelle_note BETWEEN 0 AND 20)
);
