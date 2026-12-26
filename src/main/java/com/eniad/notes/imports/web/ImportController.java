package com.eniad.notes.imports.web;

import com.eniad.notes.common.security.CurrentUser;
import com.eniad.notes.imports.dto.ImportRapport;
import com.eniad.notes.imports.dto.PageLignesImport;
import com.eniad.notes.imports.dto.RattachementRequest;
import com.eniad.notes.imports.service.ImportService;
import com.eniad.notes.pv.dto.PvResume;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;

/** F17 : import des fichiers Digit Round (tag "imports" du contrat). */
@RestController
@RequestMapping("/api/imports")
public class ImportController {

    private final ImportService importService;

    public ImportController(ImportService importService) {
        this.importService = importService;
    }

    /** deposerFichierPv : depose un fichier Digit Round et renvoie l'import et son rapport. */
    @PostMapping(path = "/pv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<ImportRapport> deposer(@RequestPart("fichier") MultipartFile fichier,
                                                 @AuthenticationPrincipal Jwt jwt) {
        ImportRapport rapport = importService.deposer(fichier, CurrentUser.identifiant(jwt));
        return ResponseEntity.created(URI.create("/api/imports/" + rapport.id())).body(rapport);
    }

    /** lireImport : rapport d'un import. */
    @GetMapping(path = "/{id}", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('SCOLARITE')")
    public ImportRapport lire(@PathVariable long id) {
        return importService.rapport(id);
    }

    /** listerLignesImport : apercu pagine des lignes lues. */
    @GetMapping(path = "/{id}/lignes", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('SCOLARITE')")
    public PageLignesImport lignes(@PathVariable long id,
                                   @RequestParam(defaultValue = "0") @Min(0) int page,
                                   @RequestParam(defaultValue = "20") @Min(1) @Max(200) int size) {
        return importService.lignes(id, page, size);
    }

    /** rattacherLignes : leve NUMERO_DUPLIQUE et ETUDIANT_INCONNU ; renvoie le rapport mis a jour. */
    @PostMapping(path = "/{id}/rattachements", consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('SCOLARITE')")
    public ImportRapport rattacher(@PathVariable long id, @Valid @RequestBody RattachementRequest requete) {
        return importService.rattacher(id, requete);
    }

    /** validerImport : cree le PV (201), ou 409 s'il reste une anomalie BLOQUANT. */
    @PostMapping(path = "/{id}/validation", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<PvResume> valider(@PathVariable long id) {
        PvResume pv = importService.valider(id);
        return ResponseEntity.created(URI.create("/api/pv/" + pv.id())).body(pv);
    }

    /** annulerImport : passe l'import au statut ANNULE (204). */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('SCOLARITE')")
    public ResponseEntity<Void> annuler(@PathVariable long id) {
        importService.annuler(id);
        return ResponseEntity.noContent().build();
    }
}
