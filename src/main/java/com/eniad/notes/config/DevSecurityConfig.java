package com.eniad.notes.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * Profil dev uniquement : sans Keycloak, chaque requete est authentifiee comme l'utilisateur
 * fictif "dev-scolarite" (role SCOLARITE), avec un Jwt comme principal pour que les
 * controleurs restent inchanges. Ne jamais activer ce profil hors du poste de developpement.
 */
@Configuration(proxyBeanMethods = false)
@Profile("dev")
public class DevSecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(DevSecurityConfig.class);
    static final String UTILISATEUR = "dev-scolarite";

    @Bean
    SecurityFilterChain devSecurityFilterChain(HttpSecurity http) throws Exception {
        log.warn("Profil dev : securite Keycloak desactivee, toutes les requetes sont faites en tant que {} (SCOLARITE)",
                UTILISATEUR);
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
                .addFilterBefore(new UtilisateurDevFilter(), AnonymousAuthenticationFilter.class);
        return http.build();
    }

    /** Place l'utilisateur dev dans le contexte de securite de la requete. */
    static final class UtilisateurDevFilter extends OncePerRequestFilter {

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
                throws ServletException, IOException {
            if (SecurityContextHolder.getContext().getAuthentication() == null) {
                Instant maintenant = Instant.now().truncatedTo(ChronoUnit.SECONDS);
                Jwt jwt = Jwt.withTokenValue("dev")
                        .header("alg", "none")
                        .subject(UTILISATEUR)
                        .claim("preferred_username", UTILISATEUR)
                        .claim("realm_access", Map.of("roles", List.of("SCOLARITE")))
                        .issuedAt(maintenant)
                        .expiresAt(maintenant.plusSeconds(3600))
                        .build();
                var context = SecurityContextHolder.createEmptyContext();
                context.setAuthentication(new JwtAuthenticationToken(jwt, SecurityConfig.rolesRealm(jwt), UTILISATEUR));
                SecurityContextHolder.setContext(context);
            }
            chain.doFilter(request, response);
        }
    }
}
