package com.eniad.notes.imports.repository;

import com.eniad.notes.imports.domain.Gravite;

/** Nombre d'anomalies d'une gravite, pour le resume du rapport. */
public record CompteParGravite(Gravite gravite, long nombre) {
}
