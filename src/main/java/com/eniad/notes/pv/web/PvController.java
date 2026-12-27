
package com.eniad.notes.pv.web;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.eniad.notes.pv.domain.DecisionJury;
import com.eniad.notes.pv.dto.AnomalieDeliberationDto;
import com.eniad.notes.pv.dto.DecisionJuryRequest;
import com.eniad.notes.pv.service.AnomalieDeliberationService;
import com.eniad.notes.pv.service.DecisionJuryService;
import com.eniad.notes.pv.service.DeliberationService;
import com.eniad.notes.pv.service.PvService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/pv")
public class PvController {

    private final PvService pvService;
    private final DeliberationService deliberationService;
    private final AnomalieDeliberationService anomalieService;
    private final DecisionJuryService decisionJuryService;

    public PvController(
            PvService pvService,
            DeliberationService deliberationService,
            AnomalieDeliberationService anomalieService,
            DecisionJuryService decisionJuryService) {

        this.pvService = pvService;
        this.deliberationService = deliberationService;
        this.anomalieService = anomalieService;
        this.decisionJuryService = decisionJuryService;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<?> recupererParId(@PathVariable Long id) {
        return ResponseEntity.ok(pvService.recupererParId(id));
    }

    @PostMapping("/{id}/deliberation")
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<Map<String, Object>> deliberer(
            @PathVariable Long id) {

        deliberationService.deliberer(id);

        return ResponseEntity.ok(Map.of(
                "message", "Deliberation effectuee avec succes.",
                "pvId", id,
                "statut", "DELIBERE"
        ));
    }

    @GetMapping("/{id}/anomalies")
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<List<AnomalieDeliberationDto>> recupererAnomalies(
            @PathVariable Long id) {

        return ResponseEntity.ok(anomalieService.recupererParPv(id));
    }

    @PostMapping("/{id}/decisions-jury")
    @PreAuthorize("hasRole('JURY')")
    public ResponseEntity<DecisionJury> enregistrerDecisionJury(
            @PathVariable Long id,
            @Valid @RequestBody DecisionJuryRequest request,
            @AuthenticationPrincipal Jwt jwt) {

        DecisionJury decision = decisionJuryService.enregistrer(
                id,
                request,
                jwt
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(decision);
    }
    @GetMapping("/{id}/decisions-jury")
    @PreAuthorize("hasRole('JURY')")
    public ResponseEntity<List<DecisionJury>> recupererDecisionsJury(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                decisionJuryService.recupererParPv(id)
        );
    }
}