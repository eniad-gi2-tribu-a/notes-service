package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.domain.ImportPv;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;

/**
 * F17, etape 1 : detection de l'encodage d'un fichier Digit Round.
 * Le fichier est lu en UTF-8 s'il est valide, sinon en Windows-1252.
 */
public final class DetecteurEncodage {

    /** Caractere de remplacement Unicode, signe d'un caractere illisible. */
    public static final char CARACTERE_ILLISIBLE = '\uFFFD';

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");
    private static final char BOM = '\uFEFF';

    private DetecteurEncodage() {
    }

    /**
     * @param encodage            {@link ImportPv#UTF_8} ou {@link ImportPv#WINDOWS_1252}
     * @param texte               contenu decode, sans BOM
     * @param caracteresIllisibles nombre de U+FFFD dans le texte (anomalie ENCODAGE_DEGRADE si > 0)
     */
    public record Decodage(String encodage, String texte, int caracteresIllisibles) {

        public boolean estDegrade() {
            return caracteresIllisibles > 0;
        }
    }

    public static Decodage decoder(byte[] contenu) {
        String texte;
        String encodage;
        try {
            texte = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(contenu))
                    .toString();
            encodage = ImportPv.UTF_8;
        } catch (CharacterCodingException e) {
            // Windows-1252 decode tous les octets ; les 5 octets non definis deviennent U+FFFD.
            texte = new String(contenu, WINDOWS_1252);
            encodage = ImportPv.WINDOWS_1252;
        }
        if (!texte.isEmpty() && texte.charAt(0) == BOM) {
            texte = texte.substring(1);
        }
        return new Decodage(encodage, texte, compterIllisibles(texte));
    }

    private static int compterIllisibles(String texte) {
        int n = 0;
        for (int i = 0; i < texte.length(); i++) {
            if (texte.charAt(i) == CARACTERE_ILLISIBLE) {
                n++;
            }
        }
        return n;
    }
}
