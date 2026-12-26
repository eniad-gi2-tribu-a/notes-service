package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.domain.AnomalieImport;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.repository.AnomalieImportRepository;
import com.eniad.notes.imports.repository.LigneImportRepository;
import org.springframework.batch.infrastructure.item.Chunk;
import org.springframework.batch.infrastructure.item.ItemWriter;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Etape 4, ecriture : lignes et notes dans les tables de travail, anomalies ESPACES_SUPERFLUS.
 * Rien n'est ecrit dans les PV.
 */
@Component
public class LignePvWriter implements ItemWriter<LigneATraiter> {

    private final LigneImportRepository lignes;
    private final AnomalieImportRepository anomalies;

    public LignePvWriter(LigneImportRepository lignes, AnomalieImportRepository anomalies) {
        this.lignes = lignes;
        this.anomalies = anomalies;
    }

    @Override
    public void write(Chunk<? extends LigneATraiter> chunk) {
        List<LigneImport> aEnregistrer = new ArrayList<>(chunk.size());
        List<AnomalieImport> espaces = new ArrayList<>();
        for (LigneATraiter item : chunk) {
            LigneImport ligne = item.ligne();
            aEnregistrer.add(ligne);
            if (!item.champsAvecEspaces().isEmpty()) {
                espaces.add(new AnomalieImport(ligne.getImportPv(), ligne.getLigneFichier(),
                        CodeAnomalie.ESPACES_SUPERFLUS,
                        "Espaces superflus supprimés (%s) pour l'étudiant %s"
                                .formatted(String.join(", ", item.champsAvecEspaces()), ligne.getEtudiantNumero())));
            }
        }
        lignes.saveAll(aEnregistrer);
        anomalies.saveAll(espaces);
    }
}
