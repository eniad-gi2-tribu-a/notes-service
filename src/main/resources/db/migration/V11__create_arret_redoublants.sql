--F16: Table de traçabilité de l'arrêt officiel de la liste des redoublants.

CREATE TABLE arret_redoublants (
    id                   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    annee_universitaire  VARCHAR(9)   NOT NULL,
    filiere_code         VARCHAR(30)  NOT NULL,
    date_arret           TIMESTAMPTZ  NOT NULL,
    auteur               VARCHAR(100) NOT NULL,
    nombre_redoublants   INTEGER      NOT NULL CHECK (nombre_redoublants >= 0),

    CONSTRAINT uk_arret_redoublants UNIQUE (annee_universitaire, filiere_code)
);

CREATE INDEX ix_arret_redoublants_annee ON arret_redoublants(annee_universitaire);