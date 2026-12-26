package com.eniad.notes.imports.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.util.Objects;

/** Une anomalie trouvee par les controles d'un import. */
@Entity
@Table(name = "anomalie_import")
public class AnomalieImport {

    private static final int MESSAGE_MAX = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "import_id", nullable = false, updatable = false)
    private ImportPv importPv;

    /** Null pour une anomalie de fichier ou d'en-tete. */
    @Column(name = "ligne_fichier")
    private Integer ligneFichier;

    @Enumerated(EnumType.STRING)
    @Column(name = "gravite", nullable = false, length = 20)
    private Gravite gravite;

    @Enumerated(EnumType.STRING)
    @Column(name = "code", nullable = false, length = 30)
    private CodeAnomalie code;

    @Column(name = "message", nullable = false, length = MESSAGE_MAX)
    private String message;

    @Column(name = "resolue", nullable = false)
    private boolean resolue;

    protected AnomalieImport() {
        // JPA
    }

    /** Cree une anomalie avec la gravite par defaut de son code. */
    public AnomalieImport(ImportPv importPv, Integer ligneFichier, CodeAnomalie code, String message) {
        this.importPv = Objects.requireNonNull(importPv);
        this.ligneFichier = ligneFichier;
        this.code = Objects.requireNonNull(code);
        this.gravite = code.gravite();
        this.message = tronquer(Objects.requireNonNull(message));
        // Une correction automatique est deja appliquee.
        this.resolue = gravite == Gravite.CORRIGE;
    }

    public static AnomalieImport surFichier(ImportPv importPv, CodeAnomalie code, String message) {
        return new AnomalieImport(importPv, null, code, message);
    }

    public void resoudre() {
        this.resolue = true;
    }

    public boolean estBloquanteOuverte() {
        return gravite == Gravite.BLOQUANT && !resolue;
    }

    private static String tronquer(String message) {
        return message.length() <= MESSAGE_MAX ? message : message.substring(0, MESSAGE_MAX - 1) + "…";
    }

    public Long getId() { return id; }
    public ImportPv getImportPv() { return importPv; }
    public Integer getLigneFichier() { return ligneFichier; }
    public Gravite getGravite() { return gravite; }
    public CodeAnomalie getCode() { return code; }
    public String getMessage() { return message; }
    public boolean isResolue() { return resolue; }
}
