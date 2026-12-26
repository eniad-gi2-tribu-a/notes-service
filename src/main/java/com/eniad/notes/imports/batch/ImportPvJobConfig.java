package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.batch.LecteurLignesPv.LigneLue;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/**
 * F17 : job importPvJob, lance au depot d'un fichier (parametre importId).
 * <ol>
 *   <li>encodageStep : encodage, ENCODAGE_DEGRADE ;</li>
 *   <li>enteteStep : en-tete et colonnes, ENTETE_INATTENDU ;</li>
 *   <li>lignesStep : lignes etudiants (lecture, traitement, ecriture par lots), ESPACES_SUPERFLUS ;</li>
 *   <li>controlesStep : controles NOTE_INVALIDE, ETUDIANT_INCONNU, ELEMENT_INCONNU, ... </li>
 * </ol>
 * Chaque etape ecrit dans sa propre transaction, dans les tables de travail seulement.
 */
@Configuration(proxyBeanMethods = false)
public class ImportPvJobConfig {

    public static final String JOB = "importPvJob";
    public static final String PARAM_IMPORT_ID = "importId";
    static final int TAILLE_LOT = 100;

    @Bean
    Job importPvJob(JobRepository jobRepository, Step encodageStep, Step enteteStep, Step lignesStep,
                    Step controlesStep) {
        return new JobBuilder(JOB, jobRepository)
                .start(encodageStep)
                .next(enteteStep)
                .next(lignesStep)
                .next(controlesStep)
                .build();
    }

    @Bean
    Step encodageStep(JobRepository jobRepository, EncodageTasklet tasklet, PlatformTransactionManager transactions) {
        return new StepBuilder("encodageStep", jobRepository).tasklet(tasklet, transactions).build();
    }

    @Bean
    Step enteteStep(JobRepository jobRepository, EnteteTasklet tasklet, PlatformTransactionManager transactions) {
        return new StepBuilder("enteteStep", jobRepository).tasklet(tasklet, transactions).build();
    }

    @Bean
    Step lignesStep(JobRepository jobRepository, LignePvReader reader, LignePvProcessor processor,
                    LignePvWriter writer, PlatformTransactionManager transactions) {
        return new StepBuilder("lignesStep", jobRepository)
                .<LigneLue, LigneATraiter>chunk(TAILLE_LOT)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .transactionManager(transactions)
                .build();
    }

    @Bean
    Step controlesStep(JobRepository jobRepository, AnomalieDetector tasklet, PlatformTransactionManager transactions) {
        return new StepBuilder("controlesStep", jobRepository).tasklet(tasklet, transactions).build();
    }
}
