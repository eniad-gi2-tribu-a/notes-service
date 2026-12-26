package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.batch.DetecteurEncodage.Decodage;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class DetecteurEncodageTest {

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    @Test
    void fichierExempleUtf8Avec49CaracteresIllisibles() throws IOException {
        Decodage decodage = DetecteurEncodage.decoder(ressource("/PV-exemple-DigitRound.txt"));

        assertThat(decodage.encodage()).isEqualTo("UTF-8");
        assertThat(decodage.caracteresIllisibles()).isEqualTo(49);
        assertThat(decodage.estDegrade()).isTrue();
        assertThat(decodage.texte()).contains("XX_DEBUT_PV_XX", "Etud_Num\uFFFDr\tEtud_Nom");
    }

    @Test
    void utf8ValideSansCaractereIllisible() {
        byte[] contenu = "Etud_Numéro\tEtud_Prénom\tFrançais".getBytes(StandardCharsets.UTF_8);

        Decodage decodage = DetecteurEncodage.decoder(contenu);

        assertThat(decodage.encodage()).isEqualTo("UTF-8");
        assertThat(decodage.texte()).isEqualTo("Etud_Numéro\tEtud_Prénom\tFrançais");
        assertThat(decodage.estDegrade()).isFalse();
    }

    @Test
    void utf8InvalideEstLuEnWindows1252() {
        // 0xE9 seul n'est pas de l'UTF-8 valide ; en Windows-1252 c'est "é".
        byte[] contenu = "Etud_Numéro\tPrénom\t12.5".getBytes(WINDOWS_1252);

        Decodage decodage = DetecteurEncodage.decoder(contenu);

        assertThat(decodage.encodage()).isEqualTo("windows-1252");
        assertThat(decodage.texte()).isEqualTo("Etud_Numéro\tPrénom\t12.5");
        assertThat(decodage.caracteresIllisibles()).isZero();
    }

    @Test
    void windows1252AvecOctetsNonDefinisEstDegrade() {
        // 0xE9 = "é" ; 0x81 et 0x9D n'ont pas de caractere en Windows-1252 et deviennent U+FFFD.
        byte[] contenu = concat("Etud_Num".getBytes(WINDOWS_1252), new byte[]{(byte) 0x81},
                "ro\tPr".getBytes(WINDOWS_1252), new byte[]{(byte) 0xE9},
                "nom\tNom".getBytes(WINDOWS_1252), new byte[]{(byte) 0x9D});

        Decodage decodage = DetecteurEncodage.decoder(contenu);

        assertThat(decodage.encodage()).isEqualTo("windows-1252");
        assertThat(decodage.texte()).isEqualTo("Etud_Num\uFFFDro\tPrénom\tNom\uFFFD");
        assertThat(decodage.caracteresIllisibles()).isEqualTo(2);
        assertThat(decodage.estDegrade()).isTrue();
    }

    @Test
    void bomUtf8Retire() {
        byte[] contenu = concat(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF},
                "XX_DEBUT_PV_XX".getBytes(StandardCharsets.UTF_8));

        Decodage decodage = DetecteurEncodage.decoder(contenu);

        assertThat(decodage.encodage()).isEqualTo("UTF-8");
        assertThat(decodage.texte()).isEqualTo("XX_DEBUT_PV_XX");
    }

    @Test
    void fichierVide() {
        Decodage decodage = DetecteurEncodage.decoder(new byte[0]);

        assertThat(decodage.encodage()).isEqualTo("UTF-8");
        assertThat(decodage.texte()).isEmpty();
        assertThat(decodage.estDegrade()).isFalse();
    }

    private static byte[] ressource(String chemin) throws IOException {
        try (InputStream in = DetecteurEncodageTest.class.getResourceAsStream(chemin)) {
            assertThat(in).as("ressource %s", chemin).isNotNull();
            return in.readAllBytes();
        }
    }

    private static byte[] concat(byte[]... parties) {
        int taille = 0;
        for (byte[] p : parties) {
            taille += p.length;
        }
        byte[] resultat = new byte[taille];
        int pos = 0;
        for (byte[] p : parties) {
            System.arraycopy(p, 0, resultat, pos, p.length);
            pos += p.length;
        }
        return resultat;
    }
}
