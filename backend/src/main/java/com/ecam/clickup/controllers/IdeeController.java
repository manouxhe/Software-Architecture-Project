package com.ecam.clickup.controllers;

import java.util.List;

import com.ecam.clickup.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClientResponseException;

import com.ecam.clickup.exceptions.AccesRefuseException;
import com.ecam.clickup.exceptions.IdeesSimilairesException;
import com.ecam.clickup.exceptions.LimiteAtteinteException;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.repositories.ImageRepository;
import com.ecam.clickup.services.IdeeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/idees")
public class IdeeController {

    private final IdeeService ideeService;
    private final ImageRepository imageRepository;

    public IdeeController(IdeeService ideeService, ImageRepository imageRepository) {
        this.ideeService = ideeService;
        this.imageRepository = imageRepository;
    }

    @GetMapping
    public List<Idee> getAll(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String categorie,
            @RequestParam(required = false) String annee,
            @RequestParam(defaultValue = "score") String tri,
            @SessionAttribute(value = "userId", required = false) Long userId) {

        return ideeService.filtrer(q, categorie, annee, tri, userId);
    }

    @GetMapping("/mes-idees")
    public List<IdeeProfilResponse> getMesIdees(@SessionAttribute("userId") Long userId) {
        return ideeService.findByAuteurId(userId).stream()
                .map(this::toProfileResponse)
                .toList();
    }

    // ADMIN: every deleted idea | ELEVE: only their own
    @GetMapping("/deleted")
    public List<IdeeProfilResponse> getDeletedIdeas(@SessionAttribute("userId") Long userId) {
        return ideeService.findDeleted(userId).stream()
                .map(this::toProfileResponse)
                .toList();
    }

    private IdeeProfilResponse toProfileResponse(Idee idee) {
        return new IdeeProfilResponse(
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
                        : "/api/images/" + idee.getId(),
                idee.getDeleteReason(),
                idee.getDeleteDate(),
                idee.getAuteur() != null ? idee.getAuteur().getPseudo() : null,
                idee.getMonVote());
    }

    @PostMapping
    public Idee creation(
            @Valid @RequestBody Idee idee,
            @RequestParam(defaultValue = "false") boolean forcer,
            @SessionAttribute("userId") Long userId) {

        return ideeService.creer(idee, forcer, userId);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(
            @PathVariable Long id,
            @RequestBody(required = false) SuppressionRequest req,
            @SessionAttribute("userId") Long userId) {

        ideeService.supprimer(id, req != null ? req.raison() : null, userId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/categorie")
    public Idee modifierCategorie(
            @PathVariable Long id,
            @RequestBody CategorieRequest req,
            @SessionAttribute("userId") Long userId) {

        return ideeService.modifierCategorie(id, req.categorie(), userId);
    }

    @ExceptionHandler(IdeesSimilairesException.class)
    public ResponseEntity<List<IdeeSimilaire>> gererDoublons(IdeesSimilairesException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getSimilaires());
    }

    @ExceptionHandler(AccesRefuseException.class)
    public ResponseEntity<String> gererAccesRefuse(AccesRefuseException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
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

    @ExceptionHandler(LimiteAtteinteException.class)
    public ResponseEntity<String> gererLimite(LimiteAtteinteException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(e.getMessage());
    }

    @PatchMapping("/{id}/annee")
    public Idee modifierAnnee(
            @PathVariable Long id,
            @RequestBody AnneeRequest req,
            @SessionAttribute("userId") Long userId) {

        return ideeService.modifierAnnee(id, req.annee(), userId);
    }

}
