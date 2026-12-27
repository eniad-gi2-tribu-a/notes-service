package com.eniad.notes.note.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "modification_note")
public class ModificationNote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", unique = true)
    private UUID eventId;

    @Column(name = "note_id", nullable = false)
    private Long noteId;

    @Column(name = "pv_id")
    private Long pvId;

    @Column(name = "annee_universitaire", length = 9)
    private String anneeUniversitaire;

    @Column(name = "semestre", length = 30)
    private String semestre;

    @Column(name = "numero", length = 30)
    private String numero;

    @Column(name = "element_code", length = 30)
    private String elementCode;

    @Column(name = "ancienne_note", precision = 5, scale = 2, nullable = false)
    private BigDecimal ancienneNote;

    @Column(name = "nouvelle_note", precision = 5, scale = 2, nullable = false)
    private BigDecimal nouvelleNote;

    @Column(name = "origine", length = 50)
    private String origine;

    @Column(name = "reclamation_id")
    private Long reclamationId;

    @Column(name = "auteur", length = 255)
    private String auteur;

    @Column(name = "motif", length = 1000)
    private String motif;

    @Column(name = "resultat_module", length = 30)
    private String resultatModule;

    @Column(name = "moyenne_semestre", precision = 5, scale = 2)
    private BigDecimal moyenneSemestre;

    @Column(name = "semestre_valide")
    private Boolean semestreValide;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    @Column(name = "date_enregistrement", nullable = false)
    private Instant dateEnregistrement;

    public ModificationNote() {
        // Constructeur utilise par JPA.
    }

    @PrePersist
    protected void prePersist() {
        if (dateEnregistrement == null) {
            dateEnregistrement = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public void setEventId(UUID eventId) {
        this.eventId = eventId;
    }

    public Long getNoteId() {
        return noteId;
    }

    public void setNoteId(Long noteId) {
        this.noteId = noteId;
    }

    public Long getPvId() {
        return pvId;
    }

    public void setPvId(Long pvId) {
        this.pvId = pvId;
    }

    public String getAnneeUniversitaire() {
        return anneeUniversitaire;
    }

    public void setAnneeUniversitaire(String anneeUniversitaire) {
        this.anneeUniversitaire = anneeUniversitaire;
    }

    public String getSemestre() {
        return semestre;
    }

    public void setSemestre(String semestre) {
        this.semestre = semestre;
    }

    public String getNumero() {
        return numero;
    }

    public void setNumero(String numero) {
        this.numero = numero;
    }

    public String getElementCode() {
        return elementCode;
    }

    public void setElementCode(String elementCode) {
        this.elementCode = elementCode;
    }

    public BigDecimal getAncienneNote() {
        return ancienneNote;
    }

    public void setAncienneNote(BigDecimal ancienneNote) {
        this.ancienneNote = ancienneNote;
    }

    public BigDecimal getNouvelleNote() {
        return nouvelleNote;
    }

    public void setNouvelleNote(BigDecimal nouvelleNote) {
        this.nouvelleNote = nouvelleNote;
    }

    public String getOrigine() {
        return origine;
    }

    public void setOrigine(String origine) {
        this.origine = origine;
    }

    public Long getReclamationId() {
        return reclamationId;
    }

    public void setReclamationId(Long reclamationId) {
        this.reclamationId = reclamationId;
    }

    public String getAuteur() {
        return auteur;
    }

    public void setAuteur(String auteur) {
        this.auteur = auteur;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public String getResultatModule() {
        return resultatModule;
    }

    public void setResultatModule(String resultatModule) {
        this.resultatModule = resultatModule;
    }

    public BigDecimal getMoyenneSemestre() {
        return moyenneSemestre;
    }

    public void setMoyenneSemestre(BigDecimal moyenneSemestre) {
        this.moyenneSemestre = moyenneSemestre;
    }

    public Boolean getSemestreValide() {
        return semestreValide;
    }

    public void setSemestreValide(Boolean semestreValide) {
        this.semestreValide = semestreValide;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(Instant occurredAt) {
        this.occurredAt = occurredAt;
    }

    public Instant getDateEnregistrement() {
        return dateEnregistrement;
    }

    public void setDateEnregistrement(Instant dateEnregistrement) {
        this.dateEnregistrement = dateEnregistrement;
    }
}