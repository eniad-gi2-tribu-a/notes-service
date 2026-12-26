-- F17 : import des fichiers Digit Round.
-- Tables de travail : rien n'est ecrit dans les PV (V2) tant que l'import n'est pas valide.

-- Un fichier depose et son en-tete lu.
CREATE TABLE import_pv (
    id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nom_fichier VARCHAR(255) NOT NULL,
    taille_octets BIGINT NOT NULL CHECK (taille_octets >= 0),
    sha256               VARCHAR(64)  NOT NULL CHECK (sha256 ~ '^[0-9a-f]{64}$'),
    encodage_detecte     VARCHAR(20)  CHECK (encodage_detecte IN ('UTF-8', 'windows-1252')),
    date_import          TIMESTAMPTZ  NOT NULL,
    auteur               VARCHAR(100) NOT NULL,
    statut               VARCHAR(20)  NOT NULL
                         CHECK (statut IN ('EN_CONTROLE', 'VALIDE', 'ANNULE')),

    -- En-tete du PV (XX_DEBUT_PV_XX ... XX_FIN_PV_XX), rempli par le job.
    annee_universitaire  VARCHAR(9)   CHECK (annee_universitaire ~ '^\d{4}-\d{4}$'),
    session              SMALLINT     CHECK (session IN (1, 2)),
    objet_elp            VARCHAR(30),
    numero_pv            VARCHAR(30),
    date_edition         DATE,
    nombre_lignes        INTEGER      NOT NULL DEFAULT 0 CHECK (nombre_lignes >= 0),

    job_execution_id     BIGINT,
    version              BIGINT       NOT NULL DEFAULT 0
);

-- Pas d'unicite sur sha256 : un second depot doit produire l'anomalie PV_DEJA_IMPORTE,
-- et un import ANNULE peut etre redepose.
CREATE INDEX ix_import_pv_sha256 ON import_pv (sha256);
CREATE INDEX ix_import_pv_entete ON import_pv (objet_elp, annee_universitaire, session, numero_pv);

-- Anomalies produites par les controles.
CREATE TABLE anomalie_import (
    id             BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    import_id      BIGINT       NOT NULL REFERENCES import_pv (id) ON DELETE CASCADE,
    ligne_fichier  INTEGER      CHECK (ligne_fichier > 0),   -- NULL : anomalie de fichier ou d'en-tete
    gravite        VARCHAR(20)  NOT NULL CHECK (gravite IN ('BLOQUANT', 'A_VERIFIER', 'CORRIGE')),
    code           VARCHAR(30)  NOT NULL CHECK (code IN (
                       'NUMERO_DUPLIQUE', 'ETUDIANT_INCONNU', 'ELEMENT_INCONNU', 'NOTE_INVALIDE',
                       'PV_DEJA_IMPORTE', 'ELIMINATOIRE_VALIDE', 'MOYENNE_INCOHERENTE',
                       'ENTETE_INATTENDU', 'ENCODAGE_DEGRADE', 'ESPACES_SUPERFLUS')),
    message        VARCHAR(500) NOT NULL,
    resolue        BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE INDEX ix_anomalie_import_import ON anomalie_import (import_id, gravite, resolue);

-- Une ligne etudiant lue dans le fichier.
CREATE TABLE ligne_import (
    id                        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    import_id                 BIGINT       NOT NULL REFERENCES import_pv (id) ON DELETE CASCADE,
    ligne_fichier             INTEGER      NOT NULL CHECK (ligne_fichier > 0),
    etudiant_numero           VARCHAR(20),               -- tel que lu dans le fichier
    etudiant_numero_rattache  VARCHAR(20),               -- fixe par POST /rattachements
    nom_lu                    VARCHAR(100),
    prenom_lu                 VARCHAR(100),
    note_semestre_brute       VARCHAR(30),               -- texte du fichier, garde pour NOTE_INVALIDE
    note_semestre_source      NUMERIC(4, 2) CHECK (note_semestre_source BETWEEN 0 AND 20),   -- NULL si absente ou invalide
    resultat_source           VARCHAR(10),
    CONSTRAINT uk_ligne_import_ligne UNIQUE (import_id, ligne_fichier)
);

-- Une note d'element (bloc ObjN_) d'une ligne. Le nombre de blocs varie d'un fichier a l'autre.
CREATE TABLE note_import (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    ligne_id         BIGINT        NOT NULL REFERENCES ligne_import (id) ON DELETE CASCADE,
    rang             SMALLINT      NOT NULL CHECK (rang > 0),   -- N de ObjN_
    element_code     VARCHAR(30)   NOT NULL,
    libelle_lu       VARCHAR(150),
    valeur_brute     VARCHAR(30),                              -- texte du fichier, garde pour NOTE_INVALIDE
    valeur           NUMERIC(4, 2) CHECK (valeur BETWEEN 0 AND 20),   -- NULL si absente ou invalide
    resultat_source  VARCHAR(10),
    CONSTRAINT uk_note_import_rang UNIQUE (ligne_id, rang)
);

CREATE INDEX ix_note_import_element ON note_import (element_code);
