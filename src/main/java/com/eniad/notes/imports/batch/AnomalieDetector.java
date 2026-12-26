package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.controle.ContexteControle;
import com.eniad.notes.imports.controle.ControleImport;
import com.eniad.notes.imports.controle.Signalement;
import com.eniad.notes.imports.domain.AnomalieImport;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.repository.AnomalieImportRepository;
import com.eniad.notes.imports.repository.ImportPvRepository;
import com.eniad.notes.imports.repository.LigneImportRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Etape 5 : controles des lignes enregistrees (un ControleImport par anomalie, dans l'ordre de @Order). */
@Component
@StepScope
public class AnomalieDetector implements Tasklet {

    private final long importId;
    private final ImportPvRepository imports;
    private final LigneImportRepository lignes;
    private final AnomalieImportRepository anomalies;
    private final List<ControleImport> controles;

    public AnomalieDetector(@Value("#{jobParameters['" + ImportPvJobConfig.PARAM_IMPORT_ID + "']}") Long importId,
                            ImportPvRepository imports, LigneImportRepository lignes,
                            AnomalieImportRepository anomalies, List<ControleImport> controles) {
        this.importId = importId;
        this.imports = imports;
        this.lignes = lignes;
        this.anomalies = anomalies;
        this.controles = List.copyOf(controles);
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        ImportPv importPv = imports.findById(importId).orElseThrow();
        List<LigneImport> lues = lignes.findAllByImportPvIdOrderByLigneFichierAsc(importId);
        importPv.definirNombreLignes(lues.size());

        ContexteControle contexte = new ContexteControle(importPv, lues);
        List<AnomalieImport> trouvees = new ArrayList<>();
        for (ControleImport controle : controles) {
            for (Signalement s : controle.controler(contexte)) {
                trouvees.add(new AnomalieImport(importPv, s.ligneFichier(), s.code(), s.message()));
            }
        }
        anomalies.saveAll(trouvees);
        return RepeatStatus.FINISHED;
    }
}
