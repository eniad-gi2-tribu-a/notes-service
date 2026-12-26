package com.eniad.notes.imports.dto;

import com.eniad.notes.imports.domain.AnomalieImport;
import com.eniad.notes.imports.domain.CodeAnomalie;
import com.eniad.notes.imports.domain.Gravite;
import com.eniad.notes.imports.domain.ImportPv;
import com.eniad.notes.imports.domain.StatutImport;

import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Schema ImportRapport du contrat : l'import et son rapport d'anomalies. */
public record ImportRapport(
        Long id,
        String nomFichier,
        long tailleOctets,
        String sha256,
        String encodageDetecte,
        Instant dateImport,
        String auteur,
        StatutImport statut,
        Entete entete,
        int nombreLignes,
        Map<Gravite, Long> resume,
        boolean validable,
        List<Anomalie> anomalies) {

    public record Entete(
            String anneeUniversitaire,
            Integer session,
            String objetElp,
            String numeroPv,
            LocalDate dateEdition) {
    }

    public record Anomalie(
            Long id,
            Integer ligneFichier,
            Gravite gravite,
            CodeAnomalie code,
            String message,
            boolean resolue) {

        static Anomalie of(AnomalieImport a) {
            return new Anomalie(a.getId(), a.getLigneFichier(), a.getGravite(), a.getCode(),
                    a.getMessage(), a.isResolue());
        }
    }

    public static ImportRapport of(ImportPv importPv, List<AnomalieImport> anomalies) {
        Map<Gravite, Long> resume = new EnumMap<>(Gravite.class);
        for (Gravite g : Gravite.values()) {
            resume.put(g, 0L);
        }
        anomalies.forEach(a -> resume.merge(a.getGravite(), 1L, Long::sum));

        Short session = importPv.getSession();
        return new ImportRapport(
                importPv.getId(),
                importPv.getNomFichier(),
                importPv.getTailleOctets(),
                importPv.getSha256(),
                importPv.getEncodageDetecte(),
                importPv.getDateImport(),
                importPv.getAuteur(),
                importPv.getStatut(),
                new Entete(importPv.getAnneeUniversitaire(), session == null ? null : session.intValue(),
                        importPv.getObjetElp(), importPv.getNumeroPv(), importPv.getDateEdition()),
                importPv.getNombreLignes(),
                resume,
                anomalies.stream().noneMatch(AnomalieImport::estBloquanteOuverte),
                anomalies.stream().map(Anomalie::of).toList());
    }
}
