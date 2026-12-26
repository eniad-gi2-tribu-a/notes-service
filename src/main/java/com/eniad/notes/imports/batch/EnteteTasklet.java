package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.batch.AnalyseurEntete.EntetePv;
import com.eniad.notes.imports.batch.AnalyseurEntete.ResultatEntete;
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

/**
 * Etapes 2 et 3 : en-tete entre XX_DEBUT_PV_XX et XX_FIN_PV_XX, ligne des colonnes,
 * anomalies ENTETE_INATTENDU. Un fichier sans la structure d'un PV fait echouer le job
 * ({@link FormatPvException}).
 */
@Component
@StepScope
public class EnteteTasklet implements Tasklet {

    private final long importId;
    private final FichierDepose fichier;
    private final ImportPvRepository imports;
    private final AnomalieImportRepository anomalies;

    public EnteteTasklet(@Value("#{jobParameters['" + ImportPvJobConfig.PARAM_IMPORT_ID + "']}") Long importId,
                         FichierDepose fichier, ImportPvRepository imports, AnomalieImportRepository anomalies) {
        this.importId = importId;
        this.fichier = fichier;
        this.imports = imports;
        this.anomalies = anomalies;
    }

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) {
        ResultatEntete resultat = AnalyseurEntete.analyser(fichier.decoder(importId).texte());
        EntetePv entete = resultat.entete();
        ImportPv importPv = imports.findById(importId).orElseThrow();
        importPv.renseignerEntete(entete.anneeUniversitaire(), entete.session(), entete.objetElp(),
                entete.numeroPv(), entete.dateEdition());
        for (String message : resultat.libellesInattendus()) {
            anomalies.save(AnomalieImport.surFichier(importPv, CodeAnomalie.ENTETE_INATTENDU, message));
        }
        return RepeatStatus.FINISHED;
    }
}
