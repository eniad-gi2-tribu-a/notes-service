package com.eniad.notes.redoublant.controller;

import com.eniad.notes.redoublant.dto.ArretResultDto;
import com.eniad.notes.redoublant.dto.RedoublantDto;
import com.eniad.notes.redoublant.service.RedoublantService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notes/redoublants")
public class RedoublantController {

    private final RedoublantService service;

    public RedoublantController(RedoublantService service) {
        this.service = service;
    }

   
    @GetMapping
    @PreAuthorize("hasAnyRole('SCOLARITE','DIRECTION','COORDONNATEUR')")
    public ResponseEntity<List<RedoublantDto>> consulter(
            @RequestParam String annee,
            @RequestParam String filiere
    ) {
        return ResponseEntity.ok(service.consulter(annee, filiere));
    }

   
    @PostMapping("/{annee}/arret")
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<ArretResultDto> arreter(
            @PathVariable String annee,
            @RequestParam String filiere,
            Authentication authentication
    ) {
        String auteur = authentication != null ? authentication.getName() : "unknown";
        return ResponseEntity.ok(service.arreterListe(annee, filiere, auteur));
    }
}