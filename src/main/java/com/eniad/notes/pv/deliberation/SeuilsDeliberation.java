package com.eniad.notes.pv.deliberation;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "eniad.deliberation")
public class SeuilsDeliberation {

    private BigDecimal seuilValidation = new BigDecimal("12");
    private BigDecimal seuilEliminatoire = new BigDecimal("5");
    private BigDecimal seuilCompensationSemestre = new BigDecimal("10");

    public BigDecimal getSeuilValidation() {
        return seuilValidation;
    }

    public void setSeuilValidation(BigDecimal seuilValidation) {
        this.seuilValidation = seuilValidation;
    }

    public BigDecimal getSeuilEliminatoire() {
        return seuilEliminatoire;
    }

    public void setSeuilEliminatoire(BigDecimal seuilEliminatoire) {
        this.seuilEliminatoire = seuilEliminatoire;
    }

    public BigDecimal getSeuilCompensationSemestre() {
        return seuilCompensationSemestre;
    }

    public void setSeuilCompensationSemestre(BigDecimal seuilCompensationSemestre) {
        this.seuilCompensationSemestre = seuilCompensationSemestre;
    }
}
