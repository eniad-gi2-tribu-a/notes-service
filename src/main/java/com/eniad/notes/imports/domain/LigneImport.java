package com.eniad.notes.imports.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Table de travail : une ligne etudiant lue dans le fichier, avant creation du PV. */
@Entity
@Table(name = "ligne_import")
public class LigneImport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "import_id", nullable = false, updatable = false)
    private ImportPv importPv;

    @Column(name = "ligne_fichier", nullable = false)
    private int ligneFichier;

    /** Numero tel que lu dans le fichier. */
    @Column(name = "etudiant_numero", length = 20)
    private String etudiantNumero;

    /** Numero fixe par la scolarite pour lever NUMERO_DUPLIQUE ou ETUDIANT_INCONNU. */
    @Column(name = "etudiant_numero_rattache", length = 20)
    private String etudiantNumeroRattache;

    @Column(name = "nom_lu", length = 100)
    private String nomLu;

    @Column(name = "prenom_lu", length = 100)
    private String prenomLu;

    /** Texte du fichier, garde pour expliquer une anomalie NOTE_INVALIDE. */
    @Column(name = "note_semestre_brute", length = 30)
    private String noteSemestreBrute;

    /** Null si la note est absente ou invalide. */
    @Column(name = "note_semestre_source", precision = 4, scale = 2)
    private BigDecimal noteSemestreSource;

    @Column(name = "resultat_source", length = 10)
    private String resultatSource;

    @OneToMany(mappedBy = "ligne", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("rang")
    @BatchSize(size = 50)
    private List<NoteImport> notes = new ArrayList<>();

    protected LigneImport() {
        // JPA
    }

    public LigneImport(ImportPv importPv, int ligneFichier, String etudiantNumero, String nomLu,
                       String prenomLu, String noteSemestreBrute, BigDecimal noteSemestreSource,
                       String resultatSource) {
        this.importPv = Objects.requireNonNull(importPv);
        this.ligneFichier = ligneFichier;
        this.etudiantNumero = etudiantNumero;
        this.nomLu = nomLu;
        this.prenomLu = prenomLu;
        this.noteSemestreBrute = noteSemestreBrute;
        this.noteSemestreSource = noteSemestreSource;
        this.resultatSource = resultatSource;
    }

    public NoteImport ajouterNote(int rang, String elementCode, String libelleLu, String valeurBrute,
                                  BigDecimal valeur, String resultatSource) {
        NoteImport note = new NoteImport(this, rang, elementCode, libelleLu, valeurBrute, valeur, resultatSource);
        notes.add(note);
        return note;
    }

    public void rattacher(String numero) {
        this.etudiantNumeroRattache = Objects.requireNonNull(numero);
    }

    /** Numero retenu pour le PV : le rattachement s'il existe, sinon le numero lu. */
    public String numeroEffectif() {
        return etudiantNumeroRattache != null ? etudiantNumeroRattache : etudiantNumero;
    }

    public Long getId() { return id; }
    public ImportPv getImportPv() { return importPv; }
    public int getLigneFichier() { return ligneFichier; }
    public String getEtudiantNumero() { return etudiantNumero; }
    public String getEtudiantNumeroRattache() { return etudiantNumeroRattache; }
    public String getNomLu() { return nomLu; }
    public String getPrenomLu() { return prenomLu; }
    public String getNoteSemestreBrute() { return noteSemestreBrute; }
    public BigDecimal getNoteSemestreSource() { return noteSemestreSource; }
    public String getResultatSource() { return resultatSource; }
    public List<NoteImport> getNotes() { return Collections.unmodifiableList(notes); }
}
