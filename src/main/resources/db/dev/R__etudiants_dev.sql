-- DEV UNIQUEMENT : lu par Flyway seulement avec le profil dev (spring.flyway.locations
-- dans application-dev.yml). En production, etudiant_connu est rempli par l'evenement
-- Kafka etudiant-admis.
--
-- L'etudiant 123456 du fichier d'exemple PV-exemple-DigitRound.txt, suppose admis par le
-- cahier des charges : l'import du fichier donne alors le rapport de la section 3.
--
-- Migration repetable (R__) : rejouee si ce fichier change, sans numero de version qui
-- divergerait de l'historique de production. ON CONFLICT la rend sans effet si la ligne existe.

-- DEV UNIQUEMENT : etudiants de test.
-- Charge par Flyway avec le profil dev.
-- En production, cette table est alimentee par Kafka.

INSERT INTO etudiant_connu (numero, nom, prenom)
VALUES
    ('123456', 'Nom', 'Prenom'),
    ('123457', 'Test', 'Etudiant1'),
    ('123458', 'Test', 'Etudiant2'),
    ('123459', 'Test', 'Etudiant3'),
    ('123460', 'Test', 'Etudiant4'),
    ('123461', 'Test', 'Etudiant5'),
    ('123462', 'Test', 'Etudiant6'),
    ('123463', 'Test', 'Etudiant7'),
    ('123464', 'Test', 'Etudiant8'),
    ('123465', 'Test', 'Etudiant9'),
    ('123466', 'Test', 'Etudiant10'),
    ('123467', 'Test', 'Etudiant11'),
    ('123468', 'Test', 'Etudiant12'),
    ('123469', 'Test', 'Etudiant13'),
    ('123470', 'Test', 'Etudiant14'),
    ('123471', 'Test', 'Etudiant15'),
    ('123472', 'Test', 'Etudiant16'),
    ('123473', 'Test', 'Etudiant17'),
    ('123474', 'Test', 'Etudiant18'),
    ('123475', 'Test', 'Etudiant19'),
    ('123476', 'Test', 'Etudiant20'),
    ('123477', 'Test', 'Etudiant21')
ON CONFLICT (numero) DO NOTHING;

