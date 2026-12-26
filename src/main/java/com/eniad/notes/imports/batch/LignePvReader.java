package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.batch.LecteurLignesPv.LigneLue;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Iterator;

/**
 * Etape 4, lecture : les lignes etudiants, entre la ligne des colonnes et XX_FIN_PV_XX.
 * Le fichier (1 Mo au plus) est lu a la premiere demande.
 */
@Component
@StepScope
public class LignePvReader implements ItemReader<LigneLue> {

    private final long importId;
    private final FichierDepose fichier;
    private Iterator<LigneLue> lignes;

    public LignePvReader(@Value("#{jobParameters['" + ImportPvJobConfig.PARAM_IMPORT_ID + "']}") Long importId,
                         FichierDepose fichier) {
        this.importId = importId;
        this.fichier = fichier;
    }

    @Override
    public LigneLue read() {
        if (lignes == null) {
            String texte = fichier.decoder(importId).texte();
            lignes = LecteurLignesPv.lire(texte, AnalyseurEntete.analyser(texte)).iterator();
        }
        return lignes.hasNext() ? lignes.next() : null;
    }
}
