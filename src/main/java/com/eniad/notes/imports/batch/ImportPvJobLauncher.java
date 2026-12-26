package com.eniad.notes.imports.batch;

import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.JobExecution;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

/**
 * Lance importPvJob pour un import et attend sa fin (lancement synchrone : le depot renvoie
 * le rapport complet, comme le contrat l'exige).
 *
 * <p>Sans spring-batch-jdbc, le JobRepository est le ResourcelessJobRepository : il ne garde
 * qu'une execution a la fois (id toujours 1) et n'est pas fait pour des jobs simultanes. Les
 * lancements sont donc serialises ; un job dure quelques dizaines de millisecondes (1 Mo au plus).
 */
@Component
public class ImportPvJobLauncher {

    private final JobOperator jobOperator;
    private final Job importPvJob;

    public ImportPvJobLauncher(JobOperator jobOperator, @Qualifier(ImportPvJobConfig.JOB) Job importPvJob) {
        this.jobOperator = jobOperator;
        this.importPvJob = importPvJob;
    }

    /**
     * @throws FormatPvException si le fichier n'a pas la structure d'un PV Digit Round
     * @throws IllegalStateException si le job echoue pour une autre raison
     */
    public synchronized void lancer(long importId) {
        JobParameters parametres = new JobParametersBuilder()
                .addLong(ImportPvJobConfig.PARAM_IMPORT_ID, importId)
                .toJobParameters();
        JobExecution execution;
        try {
            execution = jobOperator.start(importPvJob, parametres);
        } catch (Exception e) {
            throw new IllegalStateException("Lancement de " + ImportPvJobConfig.JOB + " impossible pour l'import " + importId, e);
        }
        if (execution.getStatus() != BatchStatus.COMPLETED) {
            for (Throwable cause : execution.getAllFailureExceptions()) {
                for (Throwable t = cause; t != null; t = t.getCause()) {
                    if (t instanceof FormatPvException format) {
                        throw format;
                    }
                }
            }
            IllegalStateException echec = new IllegalStateException(
                    "%s terminé en %s pour l'import %d".formatted(ImportPvJobConfig.JOB, execution.getStatus(), importId));
            execution.getAllFailureExceptions().forEach(echec::addSuppressed);
            throw echec;
        }
    }
}
