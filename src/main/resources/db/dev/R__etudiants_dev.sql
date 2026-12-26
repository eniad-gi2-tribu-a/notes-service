-- DEV UNIQUEMENT : lu par Flyway seulement avec le profil dev (spring.flyway.locations
-- dans application-dev.yml). En production, etudiant_connu est rempli par l'evenement
-- Kafka etudiant-admis.
--
-- L'etudiant 123456 du fichier d'exemple PV-exemple-DigitRound.txt, suppose admis par le
-- cahier des charges : l'import du fichier donne alors le rapport de la section 3.
--
-- Migration repetable (R__) : rejouee si ce fichier change, sans numero de version qui
-- divergerait de l'historique de production. ON CONFLICT la rend sans effet si la ligne existe.
INSERT INTO etudiant_connu (numero, nom, prenom)
VALUES ('123456', 'Nom', 'Prenom')
ON CONFLICT (numero) DO NOTHING;
