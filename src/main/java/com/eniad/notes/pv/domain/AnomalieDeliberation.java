
package com.eniad.notes.pv.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "anomalie_deliberation")
public class AnomalieDeliberation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pv_id", nullable = false)
    private ProcesVerbal pv;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ligne_id", nullable = false)
    private LignePv ligne;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "resultat_module_id", nullable = true)
    private ResultatModuleEntity resultatModule;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "note_id", nullable = true)
    private Note note;

    @Column(name = "code", nullable = false, length = 40)
    private String code;

    @Column(name = "gravite", nullable = false, length = 20)
    private String gravite = "A_VERIFIER";

    @Column(name = "message", nullable = false, length = 1000)
    private String message;

    @Column(name = "resolue", nullable = false)
    private boolean resolue = false;

    @Column(name = "date_detection", nullable = false)
    private Instant dateDetection;

    protected AnomalieDeliberation() {
        // Constructeur reserve a JPA.
    }

    /**
     * Constructeur pour une anomalie liee a un module et une note.
     */
    public AnomalieDeliberation(
            ProcesVerbal pv,
            LignePv ligne,
            ResultatModuleEntity resultatModule,
            Note note,
            String code,
            String message
    ) {
        this.pv = Objects.requireNonNull(pv);
        this.ligne = Objects.requireNonNull(ligne);
        this.resultatModule = Objects.requireNonNull(resultatModule);
        this.note = Objects.requireNonNull(note);
        this.code = Objects.requireNonNull(code);
        this.message = Objects.requireNonNull(message);
        this.gravite = "A_VERIFIER";
        this.resolue = false;
        this.dateDetection = Instant.now();
    }

    /**
     * Constructeur pour une anomalie concernant toute une ligne du PV.
     */
    public AnomalieDeliberation(
            ProcesVerbal pv,
            LignePv ligne,
            String code,
            String message
    ) {
        this.pv = Objects.requireNonNull(pv);
        this.ligne = Objects.requireNonNull(ligne);
        this.resultatModule = null;
        this.note = null;
        this.code = Objects.requireNonNull(code);
        this.message = Objects.requireNonNull(message);
        this.gravite = "A_VERIFIER";
        this.resolue = false;
        this.dateDetection = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public ProcesVerbal getPv() {
        return pv;
    }

    public LignePv getLigne() {
        return ligne;
    }

    public ResultatModuleEntity getResultatModule() {
        return resultatModule;
    }

    public Note getNote() {
        return note;
    }

    public String getCode() {
        return code;
    }

    public String getGravite() {
        return gravite;
    }

    public String getMessage() {
        return message;
    }

    public boolean isResolue() {
        return resolue;
    }

    public Instant getDateDetection() {
        return dateDetection;
    }

    public void resoudre() {
        this.resolue = true;
    }
}
