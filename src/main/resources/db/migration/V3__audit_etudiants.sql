-- Copie locale des etudiants admis, remplie par l'evenement Kafka etudiant-admis.
-- Sert au controle ETUDIANT_INCONNU de l'import (F17).
-- Le journal ModificationNote (F15) viendra ici apres les tables de notes (V2).
CREATE TABLE etudiant_connu (
    numero  VARCHAR(20)  PRIMARY KEY,
    nom     VARCHAR(100) NOT NULL,
    prenom  VARCHAR(100) NOT NULL
);
