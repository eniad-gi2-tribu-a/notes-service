-- Autoriser les anomalies portant sur toute une ligne de PV.
ALTER TABLE anomalie_deliberation
    ALTER COLUMN resultat_module_id DROP NOT NULL,
    ALTER COLUMN note_id DROP NOT NULL;

-- Une anomalie concerne soit un module et une note,
-- soit toute la ligne du PV.
ALTER TABLE anomalie_deliberation
    DROP CONSTRAINT uk_anomalie_deliberation;

ALTER TABLE anomalie_deliberation
    ADD CONSTRAINT ck_anomalie_deliberation_portee
    CHECK (
        (resultat_module_id IS NOT NULL AND note_id IS NOT NULL)
        OR
        (resultat_module_id IS NULL AND note_id IS NULL)
    );

-- Unicité des anomalies liées à un module et à une note.
CREATE UNIQUE INDEX uk_anomalie_deliberation_module_note
    ON anomalie_deliberation(resultat_module_id, note_id, code)
    WHERE resultat_module_id IS NOT NULL AND note_id IS NOT NULL;

-- Unicité des anomalies portant sur toute une ligne du PV.
CREATE UNIQUE INDEX uk_anomalie_deliberation_ligne
    ON anomalie_deliberation(ligne_id, code)
    WHERE resultat_module_id IS NULL AND note_id IS NULL;