package com.eniad.notes.imports.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/** Un fichier Digit Round depose, avec l'en-tete du PV lu par le job. */
@Entity
@Table(name = "import_pv")
public class ImportPv {

    public static final String UTF_8 = "UTF-8";
    public static final String WINDOWS_1252 = "windows-1252";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nom_fichier", nullable = false, length = 255)
    private String nomFichier;

    @Column(name = "taille_octets", nullable = false)
    private long tailleOctets;

    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;

    @Column(name = "encodage_detecte", length = 20)
    private String encodageDetecte;

    @Column(name = "date_import", nullable = false)
    private Instant dateImport;

    @Column(name = "auteur", nullable = false, length = 100)
    private String auteur;

    @Enumerated(EnumType.STRING)
    @Column(name = "statut", nullable = false, length = 20)
    private StatutImport statut;

    @Column(name = "annee_universitaire", length = 9)
    private String anneeUniversitaire;

    @Column(name = "session")
    private Short session;

    @Column(name = "objet_elp", length = 30)
    private String objetElp;

    @Column(name = "numero_pv", length = 30)
    private String numeroPv;

    @Column(name = "date_edition")
    private LocalDate dateEdition;

    @Column(name = "nombre_lignes", nullable = false)
    private int nombreLignes;

    @Column(name = "job_execution_id")
    private Long jobExecutionId;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    protected ImportPv() {
        // JPA
    }

    public ImportPv(String nomFichier, long tailleOctets, String sha256, String auteur, Instant dateImport) {
        this.nomFichier = Objects.requireNonNull(nomFichier);
        this.tailleOctets = tailleOctets;
        this.sha256 = Objects.requireNonNull(sha256);
        this.auteur = Objects.requireNonNull(auteur);
        this.dateImport = Objects.requireNonNull(dateImport);
        this.statut = StatutImport.EN_CONTROLE;
    }

    /** Renseigne l'en-tete lu entre XX_DEBUT_PV_XX et XX_FIN_PV_XX. */
    public void renseignerEntete(String anneeUniversitaire, Short session, String objetElp,
                                 String numeroPv, LocalDate dateEdition) {
        verifierEnControle();
        this.anneeUniversitaire = anneeUniversitaire;
        this.session = session;
        this.objetElp = objetElp;
        this.numeroPv = numeroPv;
        this.dateEdition = dateEdition;
    }

    public void definirEncodage(String encodage) {
        if (!UTF_8.equals(encodage) && !WINDOWS_1252.equals(encodage)) {
            throw new IllegalArgumentException("Encodage non supporte : " + encodage);
        }
        this.encodageDetecte = encodage;
    }

    public void definirNombreLignes(int nombreLignes) {
        this.nombreLignes = nombreLignes;
    }

    public void rattacherJob(long jobExecutionId) {
        this.jobExecutionId = jobExecutionId;
    }

    public void valider() {
        verifierEnControle();
        this.statut = StatutImport.VALIDE;
    }

    public void annuler() {
        verifierEnControle();
        this.statut = StatutImport.ANNULE;
    }

    public boolean estEnControle() {
        return statut == StatutImport.EN_CONTROLE;
    }

    private void verifierEnControle() {
        if (!estEnControle()) {
            throw new IllegalStateException("L'import " + id + " est " + statut);
        }
    }

    public Long getId() { return id; }
    public String getNomFichier() { return nomFichier; }
    public long getTailleOctets() { return tailleOctets; }
    public String getSha256() { return sha256; }
    public String getEncodageDetecte() { return encodageDetecte; }
    public Instant getDateImport() { return dateImport; }
    public String getAuteur() { return auteur; }
    public StatutImport getStatut() { return statut; }
    public String getAnneeUniversitaire() { return anneeUniversitaire; }
    public Short getSession() { return session; }
    public String getObjetElp() { return objetElp; }
    public String getNumeroPv() { return numeroPv; }
    public LocalDate getDateEdition() { return dateEdition; }
    public int getNombreLignes() { return nombreLignes; }
    public Long getJobExecutionId() { return jobExecutionId; }
    public long getVersion() { return version; }
}
