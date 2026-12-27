
package com.eniad.notes.pv.domain;

import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "decision_jury")
public class DecisionJury {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "pv_id", nullable = false)
    private Long pvId;

    @Column(name = "code_etudiant", nullable = false, length = 20)
    private String codeEtudiant;

    @Column(name = "code_module", length = 30)
    private String codeModule;

    @Column(name = "decision", nullable = false, length = 50)
    private String decision;

    @Column(name = "motif", nullable = false, columnDefinition = "TEXT")
    private String motif;

    @Column(name = "auteur", nullable = false, length = 100)
    private String auteur;

    @Column(name = "date_decision", nullable = false)
    private OffsetDateTime dateDecision;

    protected DecisionJury() {
        // Constructeur requis par JPA.
    }

    public DecisionJury(
            Long pvId,
            String codeEtudiant,
            String codeModule,
            String decision,
            String motif,
            String auteur
    ) {
        this.pvId = pvId;
        this.codeEtudiant = codeEtudiant;
        this.codeModule = codeModule;
        this.decision = decision;
        this.motif = motif;
        this.auteur = auteur;
        this.dateDecision = OffsetDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getPvId() {
        return pvId;
    }

    public String getCodeEtudiant() {
        return codeEtudiant;
    }

    public String getCodeModule() {
        return codeModule;
    }

    public String getDecision() {
        return decision;
    }

    public String getMotif() {
        return motif;
    }

    public String getAuteur() {
        return auteur;
    }

    public OffsetDateTime getDateDecision() {
        return dateDecision;
    }
}
