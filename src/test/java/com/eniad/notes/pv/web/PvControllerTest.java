
package com.eniad.notes.pv.web;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.eniad.notes.config.SecurityConfig;
import com.eniad.notes.pv.domain.ProcesVerbal;
import com.eniad.notes.pv.dto.AnomalieDeliberationDto;
import com.eniad.notes.pv.service.AnomalieDeliberationService;
import com.eniad.notes.pv.service.DeliberationService;
import com.eniad.notes.pv.service.DecisionJuryService;
import com.eniad.notes.pv.service.PvService;

@ActiveProfiles("test")


@WebMvcTest(PvController.class)
@Import(SecurityConfig.class)
class PvControllerTest {

    @Autowired
    MockMvc mvc;

    @MockitoBean
    PvService pvService;

    @MockitoBean
    DeliberationService deliberationService;


   @MockitoBean
    AnomalieDeliberationService anomalieService;

    @MockitoBean
    DecisionJuryService decisionJuryService;

    @MockitoBean
    JwtDecoder jwtDecoder;

    // Utilisateur ayant le rÃ´le SCOLARITE
    private static org.springframework.test.web.servlet.request.RequestPostProcessor scolarite() {
        return jwt()
                .jwt(j -> j.claim("preferred_username", "scolarite1"))
                .authorities(new SimpleGrantedAuthority("ROLE_SCOLARITE"));
    }

    // Utilisateur ayant le rÃ´le ENSEIGNANT
    private static org.springframework.test.web.servlet.request.RequestPostProcessor enseignant() {
        return jwt()
                .authorities(new SimpleGrantedAuthority("ROLE_ENSEIGNANT"));
    }

    // CrÃ©ation d'un PV de test
    private static ProcesVerbal creerPv() {
        return ProcesVerbal.depuisDigitRound(
                1L,
                "2025-2026",
                "AIIR2005",
                (short) 1,
                "PV-001",
                LocalDate.of(2026, 6, 23)
        );
    }

    // TEST 1 : SCOLARITE consulte un PV
    @Test
    void scolaritePeutConsulterUnPv() throws Exception {

        when(pvService.recupererParId(12L))
                .thenReturn(creerPv());

        mvc.perform(get("/api/pv/12").with(scolarite()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.anneeUniversitaire").value("2025-2026"))
                .andExpect(jsonPath("$.objetElp").value("AIIR2005"))
                .andExpect(jsonPath("$.statut").value("IMPORTE"))
                .andExpect(jsonPath("$.source").value("DIGIT_ROUND"));

        verify(pvService).recupererParId(12L);
    }

    // TEST 2 : SCOLARITE lance une deliberation
    @Test
    void scolaritePeutLancerUneDeliberation() throws Exception {

        mvc.perform(post("/api/pv/12/deliberation").with(scolarite()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pvId").value(12))
                .andExpect(jsonPath("$.statut").value("DELIBERE"))
                .andExpect(jsonPath("$.message")
                        .value("Deliberation effectuee avec succes."));

        verify(deliberationService).deliberer(12L);
    }

    // TEST 3 : ENSEIGNANT ne peut pas consulter un PV
    @Test
    void enseignantNePeutPasConsulterUnPv() throws Exception {

        mvc.perform(get("/api/pv/12").with(enseignant()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pvService);
    }

    // TEST 4 : ENSEIGNANT ne peut pas lancer une deliberation
    @Test
    void enseignantNePeutPasLancerUneDeliberation() throws Exception {

        mvc.perform(post("/api/pv/12/deliberation").with(enseignant()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(deliberationService);
    }

    // TEST 5 : une requete sans JWT est refusee
    @Test
    void requeteSansJetonEstRefusee() throws Exception {

        mvc.perform(get("/api/pv/12"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(pvService);
    }

    // TEST 6 : une deliberation sans JWT est refusee
    @Test
    void deliberationSansJetonEstRefusee() throws Exception {

        mvc.perform(post("/api/pv/12/deliberation"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(deliberationService);
    }

    // TEST 7 : SCOLARITE consulte les anomalies d'un PV
@Test
void scolaritePeutConsulterLesAnomaliesDunPv() throws Exception {

    AnomalieDeliberationDto anomalie = new AnomalieDeliberationDto(
            1L,
            "123456",
            "AIIR2605",
            "AIIR2615",
            new BigDecimal("4.00"),
            "ELIMINATOIRE_VALIDE",
            "A_VERIFIER",
            "La note source est valide alors que la valeur est eliminatoire.",
            false,
            Instant.parse("2026-12-23T20:00:00Z")
    );

    when(anomalieService.recupererParPv(12L))
            .thenReturn(List.of(anomalie));

    mvc.perform(get("/api/pv/12/anomalies").with(scolarite()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(1))
            .andExpect(jsonPath("$[0].etudiantNumero").value("123456"))
            .andExpect(jsonPath("$[0].moduleCode").value("AIIR2605"))
            .andExpect(jsonPath("$[0].elementCode").value("AIIR2615"))
            .andExpect(jsonPath("$[0].note").value(4.00))
            .andExpect(jsonPath("$[0].code").value("ELIMINATOIRE_VALIDE"))
            .andExpect(jsonPath("$[0].gravite").value("A_VERIFIER"))
            .andExpect(jsonPath("$[0].resolue").value(false));

    verify(anomalieService).recupererParPv(12L);
}

// TEST 8 : ENSEIGNANT ne peut pas consulter les anomalies
@Test
void enseignantNePeutPasConsulterLesAnomalies() throws Exception {

    mvc.perform(get("/api/pv/12/anomalies").with(enseignant()))
            .andExpect(status().isForbidden());

    verifyNoInteractions(anomalieService);
}
}
