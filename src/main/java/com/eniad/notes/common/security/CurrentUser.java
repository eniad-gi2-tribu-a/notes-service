package com.eniad.notes.common.security;

import org.springframework.security.oauth2.jwt.Jwt;

/** Identite de l'utilisateur connecte, lue dans le jeton Keycloak. */
public final class CurrentUser {

    private CurrentUser() {
    }

    /** Nom d'utilisateur Keycloak (preferred_username), sinon l'identifiant du jeton (sub). */
    public static String identifiant(Jwt jwt) {
        if (jwt == null) {
            throw new IllegalStateException("Aucun utilisateur authentifie");
        }
        String nom = jwt.getClaimAsString("preferred_username");
        return nom != null && !nom.isBlank() ? nom : jwt.getSubject();
    }
}
