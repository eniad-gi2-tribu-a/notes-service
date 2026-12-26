package com.eniad.notes.imports.batch;

import com.eniad.notes.imports.batch.LecteurLignesPv.LigneLue;
import com.eniad.notes.imports.batch.LecteurLignesPv.NoteLue;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.LigneImport;
import com.eniad.notes.imports.repository.ImportPvRepository;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Etape 4, traitement : une ligne lue devient une ligne de la table de travail, avec ses notes. */
@Component
@StepScope
public class LignePvProcessor implements ItemProcessor<LigneLue, LigneATraiter> {

    private final long importId;
    private final ImportPvRepository imports;

    public LignePvProcessor(@Value("#{jobParameters['" + ImportPvJobConfig.PARAM_IMPORT_ID + "']}") Long importId,
                            ImportPvRepository imports) {
        this.importId = importId;
        this.imports = imports;
    }

    @Override
    public LigneATraiter process(LigneLue lue) {
        ImportPv importPv = imports.getReferenceById(importId);
        LigneImport ligne = new LigneImport(importPv, lue.ligneFichier(), lue.etudiantNumero(), lue.nom(),
                lue.prenom(), lue.noteSemestreBrute(), lue.noteSemestre(), lue.resultat());
        for (NoteLue note : lue.notes()) {
            ligne.ajouterNote(note.rang(), note.elementCode(), note.libelle(), note.valeurBrute(), note.valeur(),
                    note.resultat());
        }
        return new LigneATraiter(ligne, lue.champsAvecEspaces());
    }
}
