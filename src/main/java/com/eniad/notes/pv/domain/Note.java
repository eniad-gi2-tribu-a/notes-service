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

import java.math.BigDecimal;
import java.util.Objects;

/** Note d'un etudiant pour un element ; valeur dans [0 ; 20], DECIMAL(4,2). */
@Entity
@Table(name = "note")
public class Note {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ligne_id", nullable = false, updatable = false)
    private LignePv ligne;

    @Column(name = "element_code", nullable = false, length = 30)
    private String elementCode;

    @Column(name = "valeur", precision = 4, scale = 2)
    private BigDecimal valeur;

    @Column(name = "resultat_source", length = 10)
    private String resultatSource;

    /** VALIDE, COMPENSE, NON_VALIDE ou ELIMINATOIRE ; rempli par la deliberation (P3). */
    @Column(name = "resultat_calcule", length = 20)
    private String resultatCalcule;

    @Column(name = "points_jury", precision = 4, scale = 2)
    private BigDecimal pointsJury;

    protected Note() {
        // JPA
    }

    Note(LignePv ligne, String elementCode, BigDecimal valeur, String resultatSource) {
        this.ligne = Objects.requireNonNull(ligne);
        this.elementCode = Objects.requireNonNull(elementCode);
        this.valeur = valeur;
        this.resultatSource = resultatSource;
    }

    public Long getId() { return id; }
    @JsonIgnore
    public LignePv getLigne() { return ligne; }
    public String getElementCode() { return elementCode; }
    public BigDecimal getValeur() { return valeur; }
    public String getResultatSource() { return resultatSource; }
    public String getResultatCalcule() { return resultatCalcule; }
    public BigDecimal getPointsJury() { return pointsJury; }



/**
 * Enregistre le resultat calcule par la deliberation.
 */
public void enregistrerResultatCalcule(String resultatCalcule) {
    this.resultatCalcule = Objects.requireNonNull(resultatCalcule);
}


/**
 * Modifie la valeur d'une note.
 *
 * La revision du PV augmente uniquement si la valeur change.
 */
public boolean modifierValeur(BigDecimal nouvelleValeur) {

    Objects.requireNonNull(
            nouvelleValeur,
            "La nouvelle note ne peut pas etre nulle."
    );

    if (nouvelleValeur.compareTo(BigDecimal.ZERO) < 0
            || nouvelleValeur.compareTo(BigDecimal.valueOf(20)) > 0) {

        throw new IllegalArgumentException(
                "La note doit etre comprise entre 0 et 20."
        );
    }

    // Ne rien faire si la valeur est identique.
    if (this.valeur != null
            && this.valeur.compareTo(nouvelleValeur) == 0) {
        return false;
    }

    // Informer le PV avant de modifier la note.
    ligne.getPv().enregistrerModificationNote();

    this.valeur = nouvelleValeur;

    // L'ancien resultat de calcul n'est plus Ã  jour.
    this.resultatCalcule = null;

    return true;
}
}
