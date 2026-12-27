-- Resultats de deliberation par etudiant et par module.
-- Une ligne par couple (ligne_pv, module_code).

CREATE TABLE resultat_module (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ligne_id        BIGINT         NOT NULL REFERENCES ligne_pv(id) ON DELETE CASCADE,
    module_code     VARCHAR(30)    NOT NULL,
    moyenne         NUMERIC(4, 2)  NOT NULL CHECK (moyenne BETWEEN 0 AND 20),
    coefficient     NUMERIC(6, 2)  NOT NULL CHECK (coefficient > 0),
    decision        VARCHAR(20)    NOT NULL
                    CHECK (decision IN ('VALIDE', 'COMPENSE', 'NON_VALIDE', 'ELIMINATOIRE')),

    CONSTRAINT uk_resultat_module UNIQUE (ligne_id, module_code)
);

CREATE INDEX ix_resultat_module_ligne ON resultat_module(ligne_id);