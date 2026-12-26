package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.batch.DetecteurEncodage.Decodage;
import com.eniad.notes.imports.repository.FichierImportRepository;
import org.springframework.stereotype.Component;

/**
 * Acces au fichier d'un import pour les etapes du job. Le decodage est deterministe : chaque
 * etape le refait depuis les octets plutot que de faire transiter le texte par le contexte du job.
 */
@Component
public class FichierDepose {

    private final FichierImportRepository fichiers;

    public FichierDepose(FichierImportRepository fichiers) {
        this.fichiers = fichiers;
    }

    public Decodage decoder(long importId) {
        return DetecteurEncodage.decoder(fichiers.findById(importId)
                .orElseThrow(() -> new IllegalStateException("Fichier absent pour l'import " + importId))
                .getContenu());
    }
}
