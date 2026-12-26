-- PV, lignes et notes : la source de verite des notes (P3, F15, F16).
-- Un PV Digit Round est cree a la validation d'un import (F17), en une transaction.

CREATE TABLE proces_verbal (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    annee_universitaire      VARCHAR(9)   NOT NULL CHECK (annee_universitaire ~ '^\d{4}-\d{4}$'),
    filiere_code             VARCHAR(30),
    semestre_code            VARCHAR(30),
    objet_elp                VARCHAR(30)  NOT NULL,
    session                  SMALLINT     NOT NULL CHECK (session IN (1, 2)),
    numero_pv                VARCHAR(30)  NOT NULL,
    date_edition             DATE,
    source                   VARCHAR(20)  NOT NULL CHECK (source IN ('DIGIT_ROUND', 'SAISIE')),
    statut                   VARCHAR(20)  NOT NULL
                             CHECK (statut IN ('IMPORTE', 'VERIFIE', 'DELIBERE', 'PUBLIE', 'DEFINITIF')),
    date_limite_reclamation  DATE,
    verrouille               BOOLEAN      NOT NULL DEFAULT FALSE,
    import_id                BIGINT       UNIQUE REFERENCES import_pv (id),   -- NULL pour une saisie
    version                  BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT uk_proces_verbal UNIQUE (objet_elp, annee_universitaire, session, numero_pv)
);

CREATE TABLE ligne_pv (
    id                    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pv_id                 BIGINT        NOT NULL REFERENCES proces_verbal (id) ON DELETE CASCADE,
    ligne_fichier         INTEGER       CHECK (ligne_fichier > 0),   -- NULL pour une saisie
    etudiant_numero       VARCHAR(20)   NOT NULL,
    nom_lu                VARCHAR(100),
    prenom_lu             VARCHAR(100),
    note_semestre_source  NUMERIC(4, 2) CHECK (note_semestre_source BETWEEN 0 AND 20),
    resultat_source       VARCHAR(10),
    moyenne_recalculee    NUMERIC(4, 2) CHECK (moyenne_recalculee BETWEEN 0 AND 20),
    resultat_calcule      VARCHAR(20),
    CONSTRAINT uk_ligne_pv_etudiant UNIQUE (pv_id, etudiant_numero)
);

CREATE TABLE note (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ligne_id          BIGINT        NOT NULL REFERENCES ligne_pv (id) ON DELETE CASCADE,
    element_code      VARCHAR(30)   NOT NULL,
    valeur            NUMERIC(4, 2) CHECK (valeur BETWEEN 0 AND 20),
    resultat_source   VARCHAR(10),
    resultat_calcule  VARCHAR(20)
                      CHECK (resultat_calcule IN ('VALIDE', 'COMPENSE', 'NON_VALIDE', 'ELIMINATOIRE')),
    points_jury       NUMERIC(4, 2) CHECK (points_jury >= 0),
    CONSTRAINT uk_note_element UNIQUE (ligne_id, element_code)
);

CREATE INDEX ix_ligne_pv_etudiant ON ligne_pv (etudiant_numero);
