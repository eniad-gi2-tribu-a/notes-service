package com.eniad.notes.imports.batch;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Normalisation des libelles lus dans le fichier : sans accent, en minuscules, espaces reduits.
 * Un caractere illisible (U+FFFD) est garde et sert de joker lors de la comparaison :
 * "Etud_Num\uFFFDr" correspond a "etud_numero".
 */
public final class ColonneNormalizer {

    public static final char ILLISIBLE = DetecteurEncodage.CARACTERE_ILLISIBLE;

    private static final Pattern MARQUES = Pattern.compile("\\p{M}+");
    private static final Pattern ESPACES = Pattern.compile("\\s+");
    /** Un caractere accentue mal encode donne 1 ou 2 U+FFFD, ou disparait. */
    private static final String JOKER_REGEX = ".{0,2}";

    private ColonneNormalizer() {
    }

    public static String normaliser(String brut) {
        if (brut == null) {
            return "";
        }
        String sansAccent = MARQUES.matcher(Normalizer.normalize(brut, Normalizer.Form.NFD)).replaceAll("");
        return ESPACES.matcher(sansAccent.toLowerCase(Locale.ROOT).strip()).replaceAll(" ");
    }

    public static boolean contientIllisible(String lu) {
        return lu.indexOf(ILLISIBLE) >= 0;
    }

    /** Vrai si le libelle lu (normalise) correspond entierement au libelle attendu. */
    public static boolean correspond(String lu, String attendu) {
        return motif(lu).matcher(attendu).matches();
    }

    /** Vrai si le libelle lu (normalise) correspond au debut du libelle attendu (libelle tronque). */
    public static boolean commencePar(String lu, String attendu) {
        return motif(lu).matcher(attendu).lookingAt();
    }

    private static Pattern motif(String lu) {
        StringBuilder regex = new StringBuilder();
        int debut = 0;
        for (int i = lu.indexOf(ILLISIBLE); i >= 0; i = lu.indexOf(ILLISIBLE, debut)) {
            regex.append(Pattern.quote(lu.substring(debut, i))).append(JOKER_REGEX);
            debut = i + 1;
            // Plusieurs U+FFFD consecutifs : un seul joker.
            while (debut < lu.length() && lu.charAt(debut) == ILLISIBLE) {
                debut++;
            }
        }
        regex.append(Pattern.quote(lu.substring(debut)));
        return Pattern.compile(regex.toString());
    }
}
