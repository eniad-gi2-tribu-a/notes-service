package com.eniad.notes.pv.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

import org.hibernate.annotations.BatchSize;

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
/** Un etudiant d'un PV ; (pv, etudiantNumero) est unique. */
@Entity
@Table(name = "ligne_pv")
public class LignePv {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pv_id", nullable = false, updatable = false)
    private ProcesVerbal pv;

    @Column(name = "ligne_fichier")
    private Integer ligneFichier;

    @Column(name = "etudiant_numero", nullable = false, length = 20)
    private String etudiantNumero;

    @Column(name = "nom_lu", length = 100)
    private String nomLu;

    @Column(name = "prenom_lu", length = 100)
    private String prenomLu;

    @Column(name = "note_semestre_source", precision = 4, scale = 2)
    private BigDecimal noteSemestreSource;

    @Column(name = "resultat_source", length = 10)
    private String resultatSource;

    /** Rempli par la deliberation (P3). */
    @Column(name = "moyenne_recalculee", precision = 4, scale = 2)
    private BigDecimal moyenneRecalculee;

    /** Rempli par la deliberation (P3). */
    @Column(name = "resultat_calcule", length = 20)
    private String resultatCalcule;

    @OneToMany(mappedBy = "ligne", cascade = CascadeType.ALL, orphanRemoval = true)
    @BatchSize(size = 50)
    private List<Note> notes = new ArrayList<>();

    @OneToMany(mappedBy = "ligne", cascade = CascadeType.ALL, orphanRemoval = true)
@OrderBy("moduleCode ASC")
private List<ResultatModuleEntity> resultatsModules = new ArrayList<>();

    protected LignePv() {
        // JPA
    }

    LignePv(ProcesVerbal pv, Integer ligneFichier, String etudiantNumero, String nomLu, String prenomLu,
            BigDecimal noteSemestreSource, String resultatSource) {
        this.pv = Objects.requireNonNull(pv);
        this.ligneFichier = ligneFichier;
        this.etudiantNumero = Objects.requireNonNull(etudiantNumero);
        this.nomLu = nomLu;
        this.prenomLu = prenomLu;
        this.noteSemestreSource = noteSemestreSource;
        this.resultatSource = resultatSource;
    }

    public Note ajouterNote(String elementCode, BigDecimal valeur, String resultatSource) {
        Note note = new Note(this, elementCode, valeur, resultatSource);
        notes.add(note);
        return note;
    }

public ResultatModuleEntity ajouterResultatModule(
        String moduleCode,
        BigDecimal moyenne,
        BigDecimal coefficient,
        String decision) {

    ResultatModuleEntity resultat = new ResultatModuleEntity(
            this,
            moduleCode,
            moyenne,
            coefficient,
            decision
    );

    resultatsModules.add(resultat);
    return resultat;
}

/**
 * Supprime les anciens resultats des modules avant une nouvelle deliberation.
 */
public void supprimerResultatsModules() {
    resultatsModules.clear();
}
    public Long getId() { return id; }
    @JsonIgnore
    public ProcesVerbal getPv() { return pv; }
    public Integer getLigneFichier() { return ligneFichier; }
    public String getEtudiantNumero() { return etudiantNumero; }
    public String getNomLu() { return nomLu; }
    public String getPrenomLu() { return prenomLu; }
    public BigDecimal getNoteSemestreSource() { return noteSemestreSource; }
    public String getResultatSource() { return resultatSource; }
    public BigDecimal getMoyenneRecalculee() { return moyenneRecalculee; }
    public String getResultatCalcule() { return resultatCalcule; }
    public List<Note> getNotes() { return Collections.unmodifiableList(notes); }

  public List<ResultatModuleEntity> getResultatsModules() {
    return Collections.unmodifiableList(resultatsModules);
}

/**
 * Enregistre la moyenne et le resultat calcules par P3.
 */
public void enregistrerDeliberation(
        BigDecimal moyenneRecalculee,
        String resultatCalcule) {

    this.moyenneRecalculee = Objects.requireNonNull(moyenneRecalculee);
    this.resultatCalcule = Objects.requireNonNull(resultatCalcule);
}


/**
 * Modifie une note existante a partir de son code element.
 */
public boolean modifierNote(
        String elementCode,
        BigDecimal nouvelleValeur) {

    Note note = notes.stream()
            .filter(n -> n.getElementCode().equals(elementCode))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(
                    "Aucune note trouvee pour l'element : " + elementCode
            ));

    return note.modifierValeur(nouvelleValeur);
}


}
