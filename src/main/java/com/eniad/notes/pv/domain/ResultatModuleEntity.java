package com.eniad.notes.pv.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Resultat de deliberation d'un etudiant pour un module.
 */
@Entity
@Table(
    name = "resultat_module",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_resultat_module",
            columnNames = {"ligne_id", "module_code"}
        )
    }
)
public class ResultatModuleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ligne_id", nullable = false)
    private LignePv ligne;

    @Column(name = "module_code", nullable = false, length = 30)
    private String moduleCode;

    @Column(name = "moyenne", nullable = false, precision = 4, scale = 2)
    private BigDecimal moyenne;

    @Column(name = "coefficient", nullable = false, precision = 6, scale = 2)
    private BigDecimal coefficient;

    @Column(name = "decision", nullable = false, length = 20)
    private String decision;

    protected ResultatModuleEntity() {
        // Constructeur reserve a JPA
    }

    public ResultatModuleEntity(
            LignePv ligne,
            String moduleCode,
            BigDecimal moyenne,
            BigDecimal coefficient,
            String decision
    ) {
        this.ligne = Objects.requireNonNull(ligne);
        this.moduleCode = Objects.requireNonNull(moduleCode);
        this.moyenne = Objects.requireNonNull(moyenne);
        this.coefficient = Objects.requireNonNull(coefficient);
        this.decision = Objects.requireNonNull(decision);
    }

    public Long getId() {
        return id;
    }

    @JsonIgnore
    public LignePv getLigne() {
        return ligne;
    }

    public String getModuleCode() {
        return moduleCode;
    }

    public BigDecimal getMoyenne() {
        return moyenne;
    }

    public BigDecimal getCoefficient() {
        return coefficient;
    }

    public String getDecision() {
        return decision;
    }
}
