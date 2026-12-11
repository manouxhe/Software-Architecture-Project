
package com.ecam.clickup.controllers;

import java.util.List;

import com.ecam.clickup.dto.SuppressionRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.bind.annotation.SessionAttribute;

import com.ecam.clickup.dto.IdeeSimilaire;
import com.ecam.clickup.dto.IdeeProfilResponse;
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

    @GetMapping("/mes-idees")
    public List<IdeeProfilResponse> getMesIdees(@SessionAttribute("userId") Long userId) {
        return ideeService.findByAuteurId(userId).stream()
                .map(idee -> new IdeeProfilResponse(
                        idee.getId(),
                        idee.getTitre(),
                        idee.getDescription(),
                        idee.getCategorie(),
                        idee.getAnneeConcernee(),
                        idee.getStatut(),
                        idee.getDateCreation(),
                        idee.getScoreUp(),
                        idee.getScoreDown(),
                        imageRepository.findByIdeeId(idee.getId()).isEmpty()
                                ? null
                                : "/api/images/" + idee.getId()))
                .toList();
    }

    private List<Idee> ajouterUrlImages(List<Idee> idees) {
        for (Idee idee : idees) {
            if (!imageRepository.findByIdeeId(idee.getId()).isEmpty()) {
                idee.setImageUrl("/api/images/" + idee.getId());
            }
        }

        return idees;
    }

    @PostMapping
    public Idee creation(
            @Valid @RequestBody Idee idee,
            @RequestParam(defaultValue = "false") boolean forcer,
            @SessionAttribute("userId") Long userId) {

        return ideeService.creer(idee, forcer, userId);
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

        List<Idee> idees = ideeService.filtrer(q, categorie, annee, tri);
        return ajouterUrlImages(idees);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(
            @PathVariable Long id,
            @RequestBody(required = false) SuppressionRequest req) {

        ideeService.supprimer(id, req != null ? req.raison() : null);
        return ResponseEntity.noContent().build();   // 204 : supprimé, rien à renvoyer
    }


}
