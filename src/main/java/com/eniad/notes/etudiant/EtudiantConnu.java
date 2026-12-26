package com.eniad.notes.etudiant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

/** Copie locale d'un etudiant admis (evenement etudiant-admis). */
@Entity
@Table(name = "etudiant_connu")
public class EtudiantConnu {

    @Id
    @Column(name = "numero", length = 20)
    private String numero;

    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;

    protected EtudiantConnu() {
        // JPA
    }

    public EtudiantConnu(String numero, String nom, String prenom) {
        this.numero = Objects.requireNonNull(numero);
        this.nom = Objects.requireNonNull(nom);
        this.prenom = Objects.requireNonNull(prenom);
    }

    public String getNumero() { return numero; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
}
