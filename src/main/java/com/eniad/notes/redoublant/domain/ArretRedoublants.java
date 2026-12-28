package com.eniad.notes.redoublant.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.Objects;


@Entity
@Table(
    name = "arret_redoublants",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_arret_redoublants",
            columnNames = {"annee_universitaire", "filiere_code"}
        )
    }
)
public class ArretRedoublants {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "annee_universitaire", nullable = false, length = 9)
    private String anneeUniversitaire;

    @Column(name = "filiere_code", nullable = false, length = 30)
    private String filiereCode;

    @Column(name = "date_arret", nullable = false)
    private Instant dateArret;

    @Column(name = "auteur", nullable = false, length = 100)
    private String auteur;

    @Column(name = "nombre_redoublants", nullable = false)
    private int nombreRedoublants;

    protected ArretRedoublants() {
        // JPA
    }

    public ArretRedoublants(
            String anneeUniversitaire,
            String filiereCode,
            Instant dateArret,
            String auteur,
            int nombreRedoublants
    ) {
        this.anneeUniversitaire = Objects.requireNonNull(anneeUniversitaire);
        this.filiereCode = Objects.requireNonNull(filiereCode);
        this.dateArret = Objects.requireNonNull(dateArret);
        this.auteur = Objects.requireNonNull(auteur);
        this.nombreRedoublants = nombreRedoublants;
    }

    public Long getId() { return id; }
    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public String getFiliereCode() { return filiereCode; }
    public Instant getDateArret() { return dateArret; }
    public String getAuteur() { return auteur; }
    public int getNombreRedoublants() { return nombreRedoublants; }
}