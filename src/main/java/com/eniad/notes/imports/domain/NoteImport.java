package com.eniad.notes.imports.domain;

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

/** Table de travail : la note d'un bloc ObjN_ d'une ligne. Creee via LigneImport.ajouterNote. */
@Entity
@Table(name = "note_import")
public class NoteImport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ligne_id", nullable = false, updatable = false)
    private LigneImport ligne;

    /** N du bloc ObjN_ dans l'en-tete des colonnes. */
    @Column(name = "rang", nullable = false)
    private short rang;

    @Column(name = "element_code", nullable = false, length = 30)
    private String elementCode;

    @Column(name = "libelle_lu", length = 150)
    private String libelleLu;

    /** Texte du fichier, garde pour expliquer une anomalie NOTE_INVALIDE. */
    @Column(name = "valeur_brute", length = 30)
    private String valeurBrute;

    /** Null si la note est absente ou invalide. */
    @Column(name = "valeur", precision = 4, scale = 2)
    private BigDecimal valeur;

    @Column(name = "resultat_source", length = 10)
    private String resultatSource;

    protected NoteImport() {
        // JPA
    }

    NoteImport(LigneImport ligne, int rang, String elementCode, String libelleLu, String valeurBrute,
               BigDecimal valeur, String resultatSource) {
        this.ligne = Objects.requireNonNull(ligne);
        this.rang = (short) rang;
        this.elementCode = Objects.requireNonNull(elementCode);
        this.libelleLu = libelleLu;
        this.valeurBrute = valeurBrute;
        this.valeur = valeur;
        this.resultatSource = resultatSource;
    }

    public Long getId() { return id; }
    public LigneImport getLigne() { return ligne; }
    public int getRang() { return rang; }
    public String getElementCode() { return elementCode; }
    public String getLibelleLu() { return libelleLu; }
    public String getValeurBrute() { return valeurBrute; }
    public BigDecimal getValeur() { return valeur; }
    public String getResultatSource() { return resultatSource; }
}
