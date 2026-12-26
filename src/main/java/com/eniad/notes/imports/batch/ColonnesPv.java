package com.eniad.notes.imports.batch;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Position (index de cellule, a partir de 0) de chaque colonne reconnue dans la ligne des noms
 * de colonnes : colonnes fixes etudiant/resultat, puis un bloc par element ObjN_.
 */
public record ColonnesPv(Map<String, Integer> fixes, List<BlocObjet> blocs, int nombreColonnes) {

    // Colonnes fixes (cles normalisees)
    public static final String ETUD_NUMERO = "etud_numero";
    public static final String ETUD_NOM = "etud_nom";
    public static final String ETUD_PRENOM = "etud_prenom";
    public static final String ETUD_NAISSANCE = "etud_naissance";
    public static final String ETUD_VILLE = "etud_ville";
    public static final String ETUD_DEP = "etud_dep";
    public static final String RESULT_NOTE = "result_note";
    public static final String RESULT_RESULTAT = "result_resultat";
    public static final String RESULT_MENTION = "result_mention";
    public static final String RESULT_SESSION = "result_session";

    // Champs d'un bloc ObjN_
    public static final String OBJ_TYPE = "type";
    public static final String OBJ_CODE = "code";
    public static final String OBJ_VERSION = "version";
    public static final String OBJ_LIBELLE = "libelle";
    public static final String OBJ_NUM_OPTION = "num_option";
    public static final String OBJ_NOTE = "note";
    public static final String OBJ_RESULTAT = "resultat";
    public static final String OBJ_MENTION = "mention";
    public static final String OBJ_POINTS_JURY = "points_jury";
    public static final String OBJ_SESSION = "session";
    public static final String OBJ_RANG = "rang";
    public static final String OBJ_OPTION = "option";
    public static final String OBJ_FREX = "frex";
    public static final String OBJ_ES1 = "es1";
    public static final String OBJ_ES2 = "es2";

    /** Cle et libelle attendu (normalise), dans l'ordre du format Digit Round. */
    private record Colonne(String cle, String libelle) {
    }

    private static final List<Colonne> FIXES = List.of(
            new Colonne(ETUD_NUMERO, "etud_numero"),
            new Colonne(ETUD_NOM, "etud_nom"),
            new Colonne(ETUD_PRENOM, "etud_prenom"),
            new Colonne(ETUD_NAISSANCE, "etud_naissance"),
            new Colonne(ETUD_VILLE, "etud_ville"),
            new Colonne(ETUD_DEP, "etud_dep."),
            new Colonne(RESULT_NOTE, "result_note_ado/20"),
            new Colonne(RESULT_RESULTAT, "result_resultat"),
            new Colonne(RESULT_MENTION, "result_mention"),
            new Colonne(RESULT_SESSION, "result_an/session"));

    private static final List<Colonne> CHAMPS_OBJET = List.of(
            new Colonne(OBJ_TYPE, "type"),
            new Colonne(OBJ_CODE, "code"),
            new Colonne(OBJ_VERSION, "version"),
            new Colonne(OBJ_LIBELLE, "libelle"),
            new Colonne(OBJ_NUM_OPTION, "numoption"),
            new Colonne(OBJ_NOTE, "note_ado/20"),
            new Colonne(OBJ_RESULTAT, "resultat"),
            new Colonne(OBJ_MENTION, "mention"),
            new Colonne(OBJ_POINTS_JURY, "ptjury/20"),
            new Colonne(OBJ_SESSION, "an/session"),
            new Colonne(OBJ_RANG, "rang"),
            new Colonne(OBJ_OPTION, "option"),
            new Colonne(OBJ_FREX, "frex"),
            new Colonne(OBJ_ES1, "es1"),
            new Colonne(OBJ_ES2, "es2"));

    public static final int NB_COLONNES_FIXES = FIXES.size();
    public static final int NB_CHAMPS_OBJET = CHAMPS_OBJET.size();

    private static final List<String> FIXES_OBLIGATOIRES =
            List.of(ETUD_NUMERO, ETUD_NOM, ETUD_PRENOM, RESULT_NOTE, RESULT_RESULTAT);
    private static final List<String> CHAMPS_OBLIGATOIRES = List.of(OBJ_CODE, OBJ_NOTE, OBJ_RESULTAT);

    private static final Pattern BLOC = Pattern.compile("^obj(\\d+)_(.+)$");

    /** Un element ObjN_ et la position de chacun de ses champs. */
    public record BlocObjet(int rang, Map<String, Integer> champs) {

        public Integer index(String champ) {
            return champs.get(champ);
        }
    }

    public Integer index(String colonneFixe) {
        return fixes.get(colonneFixe);
    }

    /** Ou placer une cellule : colonne fixe (rang null) ou champ du bloc ObjN_ de rang donne. */
    private record Placement(Integer rang, String cle) {
    }

    /**
     * Reconnait chaque colonne par son nom normalise, sinon par sa position dans le format
     * standard. Les noms non reconnus sont ajoutes a {@code inattendus} (anomalie ENTETE_INATTENDU),
     * sauf s'ils contiennent un caractere illisible (deja signale par ENCODAGE_DEGRADE).
     *
     * @throws FormatPvException si une colonne obligatoire manque ou s'il n'y a aucun bloc ObjN_
     */
    static ColonnesPv analyser(String[] cellules, int ligneFichier, List<String> inattendus) {
        Map<String, Integer> fixes = new LinkedHashMap<>();
        Map<Integer, Map<String, Integer>> blocs = new TreeMap<>();

        for (int i = 0; i < cellules.length; i++) {
            String brut = cellules[i].strip();
            if (brut.isEmpty()) {
                continue;
            }
            String lu = ColonneNormalizer.normaliser(brut);
            Optional<Placement> placement = parNom(lu).filter(p -> libre(p, fixes, blocs));
            if (placement.isEmpty()) {
                placement = parPosition(i).filter(p -> libre(p, fixes, blocs));
                if (placement.isEmpty()) {
                    inattendus.add("Colonne « %s » non reconnue (ligne %d, colonne %d), ignorée"
                            .formatted(brut, ligneFichier, i + 1));
                    continue;
                }
                if (!ColonneNormalizer.contientIllisible(lu)) {
                    inattendus.add("Colonne « %s » non reconnue (ligne %d, colonne %d), retenue par sa position comme %s"
                            .formatted(brut, ligneFichier, i + 1, nom(placement.get())));
                }
            }
            Placement p = placement.get();
            if (p.rang() == null) {
                fixes.put(p.cle(), i);
            } else {
                blocs.computeIfAbsent(p.rang(), r -> new LinkedHashMap<>()).put(p.cle(), i);
            }
        }

        for (String cle : FIXES_OBLIGATOIRES) {
            if (!fixes.containsKey(cle)) {
                throw new FormatPvException("Colonne obligatoire absente : " + cle);
            }
        }
        if (blocs.isEmpty()) {
            throw new FormatPvException("Aucun bloc ObjN_ dans la ligne des colonnes (ligne " + ligneFichier + ")");
        }
        List<BlocObjet> liste = blocs.entrySet().stream()
                .map(e -> new BlocObjet(e.getKey(), Collections.unmodifiableMap(e.getValue())))
                .toList();
        for (BlocObjet bloc : liste) {
            for (String champ : CHAMPS_OBLIGATOIRES) {
                if (bloc.index(champ) == null) {
                    throw new FormatPvException("Colonne obligatoire absente : obj%d_%s".formatted(bloc.rang(), champ));
                }
            }
        }
        return new ColonnesPv(Collections.unmodifiableMap(fixes), liste, cellules.length);
    }

    private static Optional<Placement> parNom(String lu) {
        Matcher m = BLOC.matcher(lu);
        if (m.matches()) {
            int rang = Integer.parseInt(m.group(1));
            return trouver(m.group(2), CHAMPS_OBJET).map(cle -> new Placement(rang, cle));
        }
        return trouver(lu, FIXES).map(cle -> new Placement(null, cle));
    }

    /** Correspondance exacte, sinon (libelle degrade) correspondance unique avec jokers et troncature. */
    private static Optional<String> trouver(String lu, List<Colonne> colonnes) {
        for (Colonne c : colonnes) {
            if (c.libelle().equals(lu)) {
                return Optional.of(c.cle());
            }
        }
        if (!ColonneNormalizer.contientIllisible(lu)) {
            return Optional.empty();
        }
        List<String> candidats = colonnes.stream()
                .filter(c -> ColonneNormalizer.commencePar(lu, c.libelle()))
                .map(Colonne::cle)
                .toList();
        return candidats.size() == 1 ? Optional.of(candidats.get(0)) : Optional.empty();
    }

    private static Optional<Placement> parPosition(int index) {
        if (index < NB_COLONNES_FIXES) {
            return Optional.of(new Placement(null, FIXES.get(index).cle()));
        }
        int k = index - NB_COLONNES_FIXES;
        return Optional.of(new Placement(k / NB_CHAMPS_OBJET + 1, CHAMPS_OBJET.get(k % NB_CHAMPS_OBJET).cle()));
    }

    private static boolean libre(Placement p, Map<String, Integer> fixes, Map<Integer, Map<String, Integer>> blocs) {
        return p.rang() == null
                ? !fixes.containsKey(p.cle())
                : !blocs.getOrDefault(p.rang(), Map.of()).containsKey(p.cle());
    }

    private static String nom(Placement p) {
        return p.rang() == null ? p.cle() : "obj%d_%s".formatted(p.rang(), p.cle());
    }
}
