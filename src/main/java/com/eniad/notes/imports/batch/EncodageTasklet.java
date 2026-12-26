package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.batch.DetecteurEncodage.Decodage;
import com.eniad.notes.imports.domain.AnomalieImport;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.repository.AnomalieImportRepository;
import com.eniad.notes.imports.repository.ImportPvRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.StepContribution;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.infrastructure.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Etape 1 : encodage (UTF-8, sinon Windows-1252) et anomalie ENCODAGE_DEGRADE. */
@Component
@StepScope
public class EncodageTasklet implements Tasklet {

    private final long importId;
    private final FichierDepose fichier;
    private final ImportPvRepository imports;
    private final AnomalieImportRepository anomalies;

    public EncodageTasklet(@Value("#{jobParameters['" + ImportPvJobConfig.PARAM_IMPORT_ID + "']}") Long importId,
                           FichierDepose fichier, ImportPvRepository imports, AnomalieImportRepository anomalies) {
        this.importId = importId;
        this.fichier = fichier;
        this.imports = imports;
        this.anomalies = anomalies;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        Decodage decodage = fichier.decoder(importId);
        ImportPv importPv = imports.findById(importId).orElseThrow();
        importPv.definirEncodage(decodage.encodage());
        if (decodage.estDegrade()) {
            anomalies.save(AnomalieImport.surFichier(importPv, CodeAnomalie.ENCODAGE_DEGRADE,
                    "%d caractère(s) illisible(s) (U+FFFD) dans le fichier %s ; les colonnes sont reconnues par leur position"
                            .formatted(decodage.caracteresIllisibles(), decodage.encodage())));
        }
        return RepeatStatus.FINISHED;
    }
}
