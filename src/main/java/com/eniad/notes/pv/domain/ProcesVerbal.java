package com.eniad.notes.pv.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Proces-verbal : (objetElp, anneeUniversitaire, session, numeroPv) est unique. */
@Entity
@Table(name = "proces_verbal")
public class ProcesVerbal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "annee_universitaire", nullable = false, length = 9)
    private String anneeUniversitaire;

    @Column(name = "filiere_code", length = 30)
    private String filiereCode;

    @Column(name = "semestre_code", length = 30)
    private String semestreCode;

    @Column(name = "objet_elp", nullable = false, length = 30)
    private String objetElp;

    @Column(name = "session", nullable = false)
    private short session;

    @Column(name = "numero_pv", nullable = false, length = 30)
    private String numeroPv;

    @Column(name = "date_edition")
    private LocalDate dateEdition;

    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private SourcePv source;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutPv statut;

    @Column(name = "date_limite_reclamation")
    private LocalDate dateLimiteReclamation;

    @Column(name = "verrouille", nullable = false)
    private boolean verrouille;

    /** Import Digit Round d'origine ; null pour une saisie. */
    @Column(name = "import_id", updatable = false)
    private Long importId;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @OneToMany(mappedBy = "pv", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ligneFichier")
    private List<LignePv> lignes = new ArrayList<>();

    @Column(name = "revision_notes", nullable = false)
private long revisionNotes;

@Column(name = "revision_deliberee", nullable = false)
private long revisionDeliberee;

    protected ProcesVerbal() {
        // JPA
    }

    /** PV cree a la validation d'un import Digit Round, au statut IMPORTE. */
    public static ProcesVerbal depuisDigitRound(long importId, String anneeUniversitaire, String objetElp,
                                                short session, String numeroPv, LocalDate dateEdition) {
        ProcesVerbal pv = new ProcesVerbal();
        pv.anneeUniversitaire = Objects.requireNonNull(anneeUniversitaire);
        pv.objetElp = Objects.requireNonNull(objetElp);
        pv.session = session;
        pv.numeroPv = Objects.requireNonNull(numeroPv);
        pv.dateEdition = dateEdition;
        pv.source = SourcePv.DIGIT_ROUND;
        pv.statut = StatutPv.IMPORTE;
        pv.importId = importId;
        return pv;
    }

    public LignePv ajouterLigne(Integer ligneFichier, String etudiantNumero, String nomLu, String prenomLu,
                                BigDecimal noteSemestreSource, String resultatSource) {
        LignePv ligne = new LignePv(this, ligneFichier, etudiantNumero, nomLu, prenomLu, noteSemestreSource,
                resultatSource);
        lignes.add(ligne);
        return ligne;
    }

    /**
     * Passe le PV au statut DELIBERE apres une deliberation reussie.
     */
    /**
 * Passe le PV au statut DELIBERE.
 *
 * Une nouvelle deliberation est autorisee uniquement
 * si les notes ont ete modifiees depuis la derniere deliberation.
 */
public void marquerDelibere() {

    if (verrouille) {
        throw new IllegalStateException(
                "Impossible de deliberer un PV verrouille."
        );
    }

    if (statut == StatutPv.IMPORTE || statut == StatutPv.VERIFIE) {

        // Premiere deliberation autorisee.

    } else if (statut == StatutPv.DELIBERE) {

        if (revisionNotes <= revisionDeliberee) {
            throw new IllegalStateException(
                    "Impossible de re-deliberer : aucune modification des notes."
            );
        }

    } else {

        throw new IllegalStateException(
                "Impossible de deliberer un PV au statut : " + statut
        );
    }

    this.statut = StatutPv.DELIBERE;

    // Enregistrer la version des notes qui vient d'etre deliberée.
    this.revisionDeliberee = this.revisionNotes;
}

/**
 * Signale une modification reelle d'une note.
 */
public void enregistrerModificationNote() {

    if (verrouille) {
        throw new IllegalStateException(
                "Impossible de modifier les notes d'un PV verrouille."
        );
    }

    if (statut == StatutPv.PUBLIE || statut == StatutPv.DEFINITIF) {
        throw new IllegalStateException(
                "Impossible de modifier les notes d'un PV publie ou definitif."
        );
    }

    this.revisionNotes++;
}

public long getRevisionNotes() {
    return revisionNotes;
}

public long getRevisionDeliberee() {
    return revisionDeliberee;
}
    public Long getId() { return id; }
    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public String getFiliereCode() { return filiereCode; }
    public String getSemestreCode() { return semestreCode; }
    public String getObjetElp() { return objetElp; }
    public short getSession() { return session; }
    public String getNumeroPv() { return numeroPv; }
    public LocalDate getDateEdition() { return dateEdition; }
    public SourcePv getSource() { return source; }
    public StatutPv getStatut() { return statut; }
    public LocalDate getDateLimiteReclamation() { return dateLimiteReclamation; }
    public boolean isVerrouille() { return verrouille; }
    public Long getImportId() { return importId; }
    public List<LignePv> getLignes() { return Collections.unmodifiableList(lignes); }
}
