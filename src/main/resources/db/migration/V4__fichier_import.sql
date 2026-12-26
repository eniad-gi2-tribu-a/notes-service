-- F17 : contenu du fichier depose, lu par les etapes du job importPvJob.
-- Supprime avec son import.
CREATE TABLE fichier_import (
    import_id  BIGINT PRIMARY KEY REFERENCES import_pv (id) ON DELETE CASCADE,
    contenu    BYTEA  NOT NULL
);
