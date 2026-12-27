
-- Decisions humaines prises par le jury.
-- Elles sont conservees independamment des resultats automatiques de P3.

CREATE TABLE decision_jury (
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,

    pv_id           BIGINT NOT NULL,
    code_etudiant   VARCHAR(20) NOT NULL,
    code_module     VARCHAR(30),

    decision        VARCHAR(50) NOT NULL,
    motif           TEXT NOT NULL,

    auteur          VARCHAR(100) NOT NULL,
    date_decision   TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_decision_jury_ligne
        FOREIGN KEY (pv_id, code_etudiant)
        REFERENCES ligne_pv (pv_id, etudiant_numero)
        ON DELETE CASCADE,

    CONSTRAINT ck_decision_jury_decision
        CHECK (LENGTH(TRIM(decision)) > 0),

    CONSTRAINT ck_decision_jury_motif
        CHECK (LENGTH(TRIM(motif)) > 0)
);

CREATE INDEX ix_decision_jury_pv_etudiant
    ON decision_jury (pv_id, code_etudiant);

CREATE INDEX ix_decision_jury_module
    ON decision_jury (pv_id, code_etudiant, code_module);
