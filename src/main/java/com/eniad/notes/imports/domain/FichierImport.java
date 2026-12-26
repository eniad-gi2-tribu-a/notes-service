package com.eniad.notes.imports.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.Objects;

/**
 * Contenu brut d'un fichier depose. A part de ImportPv pour ne pas le charger avec l'import :
 * seules les etapes du job importPvJob le lisent.
 */
@Entity
@Table(name = "fichier_import")
public class FichierImport {

    @Id
    @Column(name = "import_id")
    private Long importId;

    @Column(name = "contenu", nullable = false)
    private byte[] contenu;

    protected FichierImport() {
        // JPA
    }

    public FichierImport(long importId, byte[] contenu) {
        this.importId = importId;
        this.contenu = Objects.requireNonNull(contenu);
    }

    public Long getImportId() { return importId; }
    public byte[] getContenu() { return contenu; }
}
