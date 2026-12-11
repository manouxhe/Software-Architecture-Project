
package com.ecam.clickup.controllers;

import java.util.List;

import com.ecam.clickup.dto.SuppressionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientResponseException;

import com.ecam.clickup.dto.IdeeSimilaire;
import com.ecam.clickup.exceptions.IdeesSimilairesException;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.services.IdeeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/idees")
public class IdeeController {

    private final IdeeService ideeService;
    private final com.ecam.clickup.repositories.ImageRepository imageRepository;

    public IdeeController(IdeeService ideeService,
            com.ecam.clickup.repositories.ImageRepository imageRepository) {
        this.ideeService = ideeService;
        this.imageRepository = imageRepository;
    }

    /*
    @GetMapping
    public List<Idee> getAll() {
        List<Idee> idees = ideeService.findAll();

        for (Idee idee : idees) {
            if (!imageRepository.findByIdeeId(idee.getId()).isEmpty()) {
                idee.setImageUrl("/api/images/" + idee.getId());
            }
        }

        return idees;
    }

     */

    @PostMapping
    public Idee creation(
            @Valid @RequestBody Idee idee,
            @RequestParam(defaultValue = "false") boolean forcer) {

        return ideeService.creer(idee, forcer);
    }

    @ExceptionHandler(IdeesSimilairesException.class)
    public ResponseEntity<List<IdeeSimilaire>> gererDoublons(IdeesSimilairesException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getSimilaires());
    }

    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<String> gererErreurFiltre(RestClientResponseException e) {
        return ResponseEntity
                .status(e.getStatusCode())
                .body("Le texte contient des termes inappropriés.");
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> gererErreurMetier(RuntimeException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }

    @GetMapping
    public List<Idee> getAll(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String categorie,
            @RequestParam(required = false) String annee,
            @RequestParam(defaultValue = "score") String tri) {

        return ideeService.filtrer(q, categorie, annee, tri);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(
            @PathVariable Long id,
            @RequestBody(required = false) SuppressionRequest req) {

        ideeService.supprimer(id, req != null ? req.raison() : null);
        return ResponseEntity.noContent().build();   // 204 : supprimé, rien à renvoyer
    }


}
