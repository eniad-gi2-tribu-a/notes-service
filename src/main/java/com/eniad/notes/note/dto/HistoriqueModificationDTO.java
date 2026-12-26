package com.eniad.notes.note.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class HistoriqueModificationDTO {

    private Long id;
    private BigDecimal ancienneValeur;
    private BigDecimal nouvelleValeur;
    private String motif;
    private String modifiePar;
    private Instant dateModification;

    public HistoriqueModificationDTO() {
    }

    public HistoriqueModificationDTO(
            Long id,
            BigDecimal ancienneValeur,
            BigDecimal nouvelleValeur,
            String motif,
            String modifiePar,
            Instant dateModification) {

        this.id = id;
        this.ancienneValeur = ancienneValeur;
        this.nouvelleValeur = nouvelleValeur;
        this.motif = motif;
        this.modifiePar = modifiePar;
        this.dateModification = dateModification;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getAncienneValeur() {
        return ancienneValeur;
    }

    public void setAncienneValeur(BigDecimal ancienneValeur) {
        this.ancienneValeur = ancienneValeur;
    }

    public BigDecimal getNouvelleValeur() {
        return nouvelleValeur;
    }

    public void setNouvelleValeur(BigDecimal nouvelleValeur) {
        this.nouvelleValeur = nouvelleValeur;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public String getModifiePar() {
        return modifiePar;
    }

    public void setModifiePar(String modifiePar) {
        this.modifiePar = modifiePar;
    }

    public Instant getDateModification() {
        return dateModification;
    }

    public void setDateModification(Instant dateModification) {
        this.dateModification = dateModification;
    }
}