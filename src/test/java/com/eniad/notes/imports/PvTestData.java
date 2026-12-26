package com.eniad.notes.imports;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.UnaryOperator;

/** Fichiers Digit Round pour les tests : l'exemple du cahier des charges et des PV construits. */
public final class PvTestData {

    public static final String EXEMPLE = "/PV-exemple-DigitRound.txt";

    private static final List<String> COLONNES_FIXES = List.of("Etud_Numéro", "Etud_Nom", "Etud_Prénom",
            "Etud_Naissance", "Etud_Ville", "Etud_Dép.", "Result_Note_Ado/20", "Result_Résultat",
            "Result_Mention", "Result_An/session");
    private static final List<String> CHAMPS_OBJET = List.of("Type", "Code", "Version", "Libellé",
            "NumOption", "Note_Ado/20", "Résultat", "Mention", "PtJury/20", "An/Session", "Rang", "Option",
            "FrEX", "ES1", "ES2");

    private PvTestData() {
    }

    public static byte[] exemple() {
        try (InputStream in = PvTestData.class.getResourceAsStream(EXEMPLE)) {
            if (in == null) {
                throw new IllegalStateException("Ressource absente : " + EXEMPLE);
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static Pv pv() {
        return new Pv();
    }

    /** PV correct par defaut ; chaque methode remplace une partie. */
    public static final class Pv {

        private String ligneEdition = "Le \t23/06/2026 a 13:08\t par : \tUSER";
        private String ligneAnnee = "\t\tANNEE UNIVERSITAIRE \t2025\t/\t2026";
        private String ligneTitre = "\t\tPROCES-VERBAL PROVISOIRE DE DELIBERATION";
        private String ligneSession = "\t\tSESSION \t1\tADMISSION";
        private String ligneObjet = "Objet \tELP\tAIIR2005\t\tS2 Filiere\tNuméro PV \t1";
        private int blocs = 2;
        private UnaryOperator<List<String>> modifColonnes = UnaryOperator.identity();
        private boolean fin = true;
        private final List<IntFunction<String>> etudiants = new ArrayList<>();

        public Pv annee(String ligne) { this.ligneAnnee = ligne; return this; }
        public Pv titre(String ligne) { this.ligneTitre = ligne; return this; }
        public Pv session(String ligne) { this.ligneSession = ligne; return this; }
        public Pv objet(String ligne) { this.ligneObjet = ligne; return this; }
        public Pv blocs(int blocs) { this.blocs = blocs; return this; }
        public Pv sansFin() { this.fin = false; return this; }

        /** Ajoute une ligne telle quelle (cellules separees par des tabulations). */
        public Pv ligne(String brute) {
            etudiants.add(blocs -> brute);
            return this;
        }

        /**
         * Ajoute une ligne etudiant. Le bloc N a le code AIIR2N05 et le libelle "ELEMENT N" ;
         * une note null laisse le bloc vide (element absent).
         */
        public Pv etudiant(String numero, String nom, String prenom, String ville, String noteSemestre,
                           String... notes) {
            etudiants.add(blocs -> {
                List<String> cellules = new ArrayList<>(List.of(numero, nom, prenom, "02/02/2002", ville, "007",
                        noteSemestre, "V", "", ""));
                for (int n = 1; n <= blocs; n++) {
                    String note = n <= notes.length ? notes[n - 1] : "12";
                    String[] bloc = new String[CHAMPS_OBJET.size()];
                    Arrays.fill(bloc, "");
                    if (note != null) {
                        bloc[0] = "ELP";
                        bloc[1] = "AIIR2" + n + "05";
                        bloc[3] = "ELEMENT " + n;
                        bloc[5] = note;
                        bloc[6] = "V";
                    }
                    cellules.addAll(List.of(bloc));
                }
                return String.join("\t", cellules);
            });
            return this;
        }

        /** Remplace le nom de la colonne a l'index donne (0 = Etud_Numero). */
        public Pv colonne(int index, String nom) {
            UnaryOperator<List<String>> avant = modifColonnes;
            modifColonnes = cols -> {
                List<String> l = avant.apply(cols);
                l.set(index, nom);
                return l;
            };
            return this;
        }

        public List<String> colonnes() {
            List<String> cols = new ArrayList<>(COLONNES_FIXES);
            for (int n = 1; n <= blocs; n++) {
                for (String champ : CHAMPS_OBJET) {
                    cols.add("Obj" + n + "_" + champ);
                }
            }
            return modifColonnes.apply(cols);
        }

        public String texte() {
            List<String> lignes = new ArrayList<>(List.of(
                    ligneEdition,
                    "XX_DEBUT_PV_XX",
                    ligneAnnee,
                    ligneTitre,
                    ligneSession,
                    "\t",
                    ligneObjet,
                    "\t",
                    "PIED DE PAGE \tGAUCHE\tLe président du jury :\tCENTRE\t\tDROIT\tLes membres du jury :",
                    "\t",
                    String.join("\t", colonnes()),
                    "\t"));
            etudiants.forEach(e -> lignes.add(e.apply(blocs)));
            if (fin) {
                lignes.add("XX_FIN_PV_XX");
            }
            return String.join("\r\n", lignes) + "\r\n";
        }
    }
}
