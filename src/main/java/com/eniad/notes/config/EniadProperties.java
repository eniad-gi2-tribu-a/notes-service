package com.eniad.notes.config;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

/** Proprietes "eniad.*" du service. */
@Validated
@ConfigurationProperties(prefix = "eniad")
public class EniadProperties {

    private final Import importConfig = new Import();
    private final Deliberation deliberation = new Deliberation();

    /** Proprietes "eniad.import.*" ("import" est un mot reserve Java, d'ou le nom du champ). */
    public Import getImport() {
        return importConfig;
    }

    /** Proprietes "eniad.deliberation.*". */
    public Deliberation getDeliberation() {
        return deliberation;
    }

    public static class Import {

        /** Taille maximale d'un fichier Digit Round depose, en Ko. */
        @Positive
        private long tailleMaxKo = 1024;

        public long getTailleMaxKo() {
            return tailleMaxKo;
        }

        public void setTailleMaxKo(long tailleMaxKo) {
            this.tailleMaxKo = tailleMaxKo;
        }

        public long tailleMaxOctets() {
            return tailleMaxKo * 1024;
        }
    }

    /** Seuils de deliberation (section 6 des conventions communes). */
    public static class Deliberation {

        /** Note a partir de laquelle un module est valide. */
        private BigDecimal seuilValidation = BigDecimal.valueOf(12);

        /** Note en dessous de laquelle un module est eliminatoire (jamais compense). */
        private BigDecimal seuilEliminatoire = BigDecimal.valueOf(5);

        /** Moyenne de semestre a partir de laquelle les modules entre les deux seuils sont compenses. */
        private BigDecimal seuilCompensationSemestre = BigDecimal.valueOf(10);

        public BigDecimal getSeuilValidation() { return seuilValidation; }
        public void setSeuilValidation(BigDecimal v) { this.seuilValidation = v; }
        public BigDecimal getSeuilEliminatoire() { return seuilEliminatoire; }
        public void setSeuilEliminatoire(BigDecimal v) { this.seuilEliminatoire = v; }
        public BigDecimal getSeuilCompensationSemestre() { return seuilCompensationSemestre; }
        public void setSeuilCompensationSemestre(BigDecimal v) { this.seuilCompensationSemestre = v; }
    }
}
