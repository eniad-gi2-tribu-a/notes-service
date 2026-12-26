package com.eniad.notes.imports.batch;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


public final class AnalyseurEntete {
    public static final String DEBUT = "XX_DEBUT_PV_XX";
    public static final String FIN = "XX_FIN_PV_XX";
    
    private static final int LIGNE_ANNEE = 0;
    private static final int LIGNE_TITRE = 1;
    private static final int LIGNE_SESSION = 2;
    private static final int LIGNE_OBJET = 3;



   
    private static final int CELLULE_LIBELLE_OBJET = 0;
    private static final int CELLULE_TYPE_OBJET = 1;
    private static final int CELLULE_CODE_OBJET = 2;
    private static final int CELLULE_LIBELLE_NUMERO_PV = 5;

    private static final Pattern ANNEES = Pattern.compile("(\\d{4})\\D+(\\d{4})");
    private static final Pattern DATE = Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b");
    private static final Pattern SESSION = Pattern.compile("[12]");
    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private AnalyseurEntete() {
    }

   
    public record EntetePv(String anneeUniversitaire, Short session, String objetElp, String numeroPv,
                           LocalDate dateEdition) {
    }

    /**
     * @param ligneColonnes          numero (a partir de 1) de la ligne des noms de colonnes
     * @param ligneFin               numero de la ligne XX_FIN_PV_XX ; les lignes etudiants sont entre les deux
     * @param libellesInattendus     un message par anomalie ENTETE_INATTENDU
     */
    public record ResultatEntete(EntetePv entete, ColonnesPv colonnes, int ligneColonnes, int ligneFin,
                                 List<String> libellesInattendus) {
    }

    /** @throws FormatPvException si le fichier n'a pas la structure attendue */
    public static ResultatEntete analyser(String texte) {
        String[] lignes = texte.split("\\r?\\n", -1);

        int debut = chercherMarqueur(lignes, DEBUT, 0);
        if (debut < 0) {
            throw new FormatPvException("Marqueur " + DEBUT + " introuvable");
        }
        int fin = chercherMarqueur(lignes, FIN, debut + 1);
        if (fin < 0) {
            throw new FormatPvException("Marqueur " + FIN + " introuvable apres " + DEBUT);
        }

        // Ligne des colonnes : la premiere qui a au moins autant de cellules que les colonnes fixes.
        int colonnes = -1;
        for (int i = debut + 1; i < fin && colonnes < 0; i++) {
            if (nombreNonVides(cellules(lignes[i])) >= ColonnesPv.NB_COLONNES_FIXES) {
                colonnes = i;
            }
        }
        if (colonnes < 0) {
            throw new FormatPvException("Ligne des noms de colonnes introuvable entre " + DEBUT + " et " + FIN);
        }

        List<Integer> entete = new ArrayList<>();
        for (int i = debut + 1; i < colonnes; i++) {
            if (nombreNonVides(cellules(lignes[i])) > 0) {
                entete.add(i);
            }
        }

        List<String> inattendus = new ArrayList<>();
        Lecture lecture = new Lecture(lignes, entete, inattendus);
        String annee = lecture.annee();
        lecture.verifierTitre();
        Short session = lecture.session();
        String objetElp = lecture.objetElp();
        String numeroPv = lecture.numeroPv();
        EntetePv valeurs = new EntetePv(annee, session, objetElp, numeroPv, dateEdition(lignes, debut));

        ColonnesPv colonnesPv = ColonnesPv.analyser(cellules(lignes[colonnes]), colonnes + 1, inattendus);
        return new ResultatEntete(valeurs, colonnesPv, colonnes + 1, fin + 1, List.copyOf(inattendus));
    }

    /** Lecture des valeurs de l'en-tete, ligne par ligne. */
    private record Lecture(String[] lignes, List<Integer> entete, List<String> inattendus) {

        String annee() {
            int i = ligne(LIGNE_ANNEE, "année universitaire");
            verifierLibelle(i, premiereNonVide(cellules(lignes[i])), "ANNEE UNIVERSITAIRE", "annee universitaire");
            Matcher m = ANNEES.matcher(lignes[i]);
            if (!m.find()) {
                throw new FormatPvException("Année universitaire introuvable (ligne %d)".formatted(i + 1));
            }
            int premiere = Integer.parseInt(m.group(1));
            int seconde = Integer.parseInt(m.group(2));
            if (seconde != premiere + 1) {
                throw new FormatPvException("Année universitaire incohérente (ligne %d) : %d/%d"
                        .formatted(i + 1, premiere, seconde));
            }
            return premiere + "-" + seconde;
        }

        /** Le titre ne porte aucune valeur ; seul son libelle est controle. */
        void verifierTitre() {
            int i = ligne(LIGNE_TITRE, "titre");
            verifierLibelle(i, premiereNonVide(cellules(lignes[i])),
                    "PROCES-VERBAL ... DE DELIBERATION",
                    "proces-verbal provisoire de deliberation",
                    "proces-verbal definitif de deliberation",
                    "proces-verbal de deliberation");
        }

        Short session() {
            int i = ligne(LIGNE_SESSION, "session");
            String[] c = cellules(lignes[i]);
            int libelle = indexPremiereNonVide(c);
            verifierLibelle(i, c[libelle], "SESSION", "session");
            String valeur = cellule(c, libelle + 1);
            if (!SESSION.matcher(valeur).matches()) {
                throw new FormatPvException("Session invalide (ligne %d) : « %s », attendu 1 ou 2"
                        .formatted(i + 1, valeur));
            }
            return Short.valueOf(valeur);
        }

        String objetElp() {
            int i = ligne(LIGNE_OBJET, "objet");
            String[] c = cellules(lignes[i]);
            verifierLibelle(i, cellule(c, CELLULE_LIBELLE_OBJET), "Objet", "objet");
            verifierLibelle(i, cellule(c, CELLULE_TYPE_OBJET), "ELP", "elp");
            verifierLibelle(i, cellule(c, CELLULE_LIBELLE_NUMERO_PV), "Numéro PV", "numero pv");
            String code = cellule(c, CELLULE_CODE_OBJET);
            if (code.isEmpty()) {
                throw new FormatPvException("Code ELP de l'objet introuvable (ligne %d)".formatted(i + 1));
            }
            return code;
        }

        String numeroPv() {
            int i = ligne(LIGNE_OBJET, "objet");
            String[] c = cellules(lignes[i]);
            // Derniere cellule non vide, apres le libelle "Numero PV".
            for (int k = c.length - 1; k > CELLULE_LIBELLE_NUMERO_PV; k--) {
                if (!c[k].isBlank()) {
                    return c[k].strip();
                }
            }
            throw new FormatPvException("Numéro de PV introuvable (ligne %d)".formatted(i + 1));
        }

        private int ligne(int rang, String description) {
            if (rang >= entete.size()) {
                throw new FormatPvException("En-tête incomplet : ligne « %s » absente".formatted(description));
            }
            return entete.get(rang);
        }

        private void verifierLibelle(int ligne, String brut, String affichage, String... attendus) {
            String lu = ColonneNormalizer.normaliser(brut).replaceAll("\\s*:$", "");
            for (String attendu : attendus) {
                if (ColonneNormalizer.correspond(lu, attendu)) {
                    return;
                }
            }
            inattendus.add("Libellé d'en-tête non reconnu (ligne %d) : « %s », attendu « %s »"
                    .formatted(ligne + 1, brut.strip(), affichage));
        }
    }

    /** Date d'edition : premiere date jj/mm/aaaa des lignes qui precedent XX_DEBUT_PV_XX. */
    private static LocalDate dateEdition(String[] lignes, int debut) {
        for (int i = 0; i < debut; i++) {
            Matcher m = DATE.matcher(lignes[i]);
            if (m.find()) {
                try {
                    return LocalDate.parse(m.group(1), FORMAT_DATE);
                } catch (DateTimeParseException e) {
                    return null;
                }
            }
        }
        return null;
    }

    private static int chercherMarqueur(String[] lignes, String marqueur, int depuis) {
        for (int i = depuis; i < lignes.length; i++) {
            if (lignes[i].strip().equals(marqueur)) {
                return i;
            }
        }
        return -1;
    }

    static String[] cellules(String ligne) {
        return ligne.split("\t", -1);
    }

    private static String cellule(String[] cellules, int index) {
        return index < cellules.length ? cellules[index].strip() : "";
    }

    private static int nombreNonVides(String[] cellules) {
        int n = 0;
        for (String c : cellules) {
            if (!c.isBlank()) {
                n++;
            }
        }
        return n;
    }

    private static int indexPremiereNonVide(String[] cellules) {
        for (int i = 0; i < cellules.length; i++) {
            if (!cellules[i].isBlank()) {
                return i;
            }
        }
        return 0;
    }

    private static String premiereNonVide(String[] cellules) {
        return cellules[indexPremiereNonVide(cellules)];
    }
}
