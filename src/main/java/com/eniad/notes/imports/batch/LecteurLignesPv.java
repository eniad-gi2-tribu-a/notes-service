package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.batch.AnalyseurEntete.ResultatEntete;
import com.eniad.notes.imports.batch.ColonnesPv.BlocObjet;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static com.eniad.notes.imports.batch.ColonnesPv.*;

/**
 * F17, etape 4 : lecture des lignes etudiants, entre la ligne des colonnes et XX_FIN_PV_XX.
 * Chaque cellule est debarrassee de ses espaces superflus ; les notes sont converties en
 * nombres (point ou virgule decimale). Une note non numerique, hors [0 ; 20] ou a plus de
 * deux decimales est gardee en texte avec une valeur nulle (anomalie NOTE_INVALIDE plus tard).
 */
public final class LecteurLignesPv {

    private static final Pattern ESPACES = Pattern.compile("\\s+");
    private static final Pattern NOTE = Pattern.compile("\\d{1,2}([.,]\\d{1,2})?");
    private static final BigDecimal NOTE_MAX = BigDecimal.valueOf(20);

    // Longueurs des colonnes de ligne_import et note_import (V1__import.sql)
    private static final int NUMERO_MAX = 20;
    private static final int NOM_MAX = 100;
    private static final int CODE_MAX = 30;
    private static final int LIBELLE_MAX = 150;
    private static final int VALEUR_BRUTE_MAX = 30;
    private static final int RESULTAT_MAX = 10;

    private LecteurLignesPv() {
    }

    /** Note d'un bloc ObjN_. {@code valeur} est nulle si la note est absente ou invalide. */
    public record NoteLue(int rang, String elementCode, String libelle, String valeurBrute, BigDecimal valeur,
                          String resultat) {
    }

    /**
     * Une ligne etudiant, cellules nettoyees.
     *
     * @param champsAvecEspaces champs (nom, prénom, ville) dont des espaces superflus ont ete retires
     */
    public record LigneLue(int ligneFichier, String etudiantNumero, String nom, String prenom,
                           String noteSemestreBrute, BigDecimal noteSemestre, String resultat,
                           List<NoteLue> notes, List<String> champsAvecEspaces) {

        public boolean aDesEspacesSuperflus() {
            return !champsAvecEspaces.isEmpty();
        }
    }

    public static List<LigneLue> lire(String texte, ResultatEntete entete) {
        String[] lignes = texte.split("\\r?\\n", -1);
        // ligneColonnes et ligneFin sont numerotees a partir de 1 : l'index de la ligne
        // qui suit les colonnes vaut ligneColonnes, celui de XX_FIN_PV_XX vaut ligneFin - 1.
        List<LigneLue> resultat = new ArrayList<>();
        for (int i = entete.ligneColonnes(); i < entete.ligneFin() - 1; i++) {
            LigneLue ligne = lireLigne(AnalyseurEntete.cellules(lignes[i]), i + 1, entete.colonnes());
            if (ligne != null) {
                resultat.add(ligne);
            }
        }
        return resultat;
    }

    /** @return la ligne lue, ou null si toutes ses cellules sont vides */
    static LigneLue lireLigne(String[] cellules, int ligneFichier, ColonnesPv colonnes) {
        if (estVide(cellules)) {
            return null;
        }
        List<String> champsAvecEspaces = new ArrayList<>();
        String nom = texteSignale(cellules, colonnes.index(ETUD_NOM), "nom", champsAvecEspaces);
        String prenom = texteSignale(cellules, colonnes.index(ETUD_PRENOM), "prénom", champsAvecEspaces);
        texteSignale(cellules, colonnes.index(ETUD_VILLE), "ville", champsAvecEspaces);

        String noteBrute = texte(cellules, colonnes.index(RESULT_NOTE));
        List<NoteLue> notes = new ArrayList<>();
        for (BlocObjet bloc : colonnes.blocs()) {
            String code = texte(cellules, bloc.index(OBJ_CODE));
            if (code == null) {
                continue; // element absent pour cet etudiant
            }
            String valeurBrute = texte(cellules, bloc.index(OBJ_NOTE));
            notes.add(new NoteLue(
                    bloc.rang(),
                    tronquer(code, CODE_MAX),
                    tronquer(texte(cellules, bloc.index(OBJ_LIBELLE)), LIBELLE_MAX),
                    tronquer(valeurBrute, VALEUR_BRUTE_MAX),
                    convertirNote(valeurBrute),
                    tronquer(texte(cellules, bloc.index(OBJ_RESULTAT)), RESULTAT_MAX)));
        }

        return new LigneLue(
                ligneFichier,
                tronquer(texte(cellules, colonnes.index(ETUD_NUMERO)), NUMERO_MAX),
                tronquer(nom, NOM_MAX),
                tronquer(prenom, NOM_MAX),
                noteBrute,
                convertirNote(noteBrute),
                tronquer(texte(cellules, colonnes.index(RESULT_RESULTAT)), RESULTAT_MAX),
                List.copyOf(notes),
                List.copyOf(champsAvecEspaces));
    }

    /** "12", "12.5", "12,50" -> 12.00, 12.50, 12.50 ; null si absente, non numerique ou hors [0 ; 20]. */
    public static BigDecimal convertirNote(String brut) {
        if (brut == null || !NOTE.matcher(brut).matches()) {
            return null;
        }
        BigDecimal note = new BigDecimal(brut.replace(',', '.')).setScale(2);
        return note.compareTo(NOTE_MAX) > 0 ? null : note;
    }

    /** Cellule nettoyee : sans espace en debut ou fin, espaces internes reduits a un seul ; null si vide. */
    static String nettoyer(String brut) {
        if (brut == null) {
            return null;
        }
        String propre = ESPACES.matcher(brut.strip()).replaceAll(" ");
        return propre.isEmpty() ? null : propre;
    }

    private static String texte(String[] cellules, Integer index) {
        return index == null || index >= cellules.length ? null : nettoyer(cellules[index]);
    }

    private static String texteSignale(String[] cellules, Integer index, String champ, List<String> signales) {
        if (index == null || index >= cellules.length) {
            return null;
        }
        String brut = cellules[index];
        String propre = nettoyer(brut);
        if (propre != null && !propre.equals(brut)) {
            signales.add(champ);
        }
        return propre;
    }

    private static boolean estVide(String[] cellules) {
        for (String c : cellules) {
            if (!c.isBlank()) {
                return false;
            }
        }
        return true;
    }

    private static String tronquer(String valeur, int max) {
        return valeur == null || valeur.length() <= max ? valeur : valeur.substring(0, max);
    }
}
