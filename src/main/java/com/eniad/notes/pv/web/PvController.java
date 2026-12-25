package com.eniad.notes.pv.web;

import com.eniad.notes.pv.dto.AnomalieDeliberationDto;
import com.eniad.notes.pv.service.AnomalieDeliberationService;
import com.eniad.notes.pv.service.DeliberationService;
import com.eniad.notes.pv.service.PvService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pv")
public class PvController {

    private final PvService pvService;
    private final DeliberationService deliberationService;
    private final AnomalieDeliberationService anomalieService;

    public PvController(
            PvService pvService,
            DeliberationService deliberationService,
            AnomalieDeliberationService anomalieService) {
        this.pvService = pvService;
        this.deliberationService = deliberationService;
        this.anomalieService = anomalieService;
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
}