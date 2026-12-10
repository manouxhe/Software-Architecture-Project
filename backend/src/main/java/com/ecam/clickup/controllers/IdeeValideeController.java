package com.ecam.clickup.controllers;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.multipart.MultipartFile;

import com.ecam.clickup.models.IdeeValidee;
import com.ecam.clickup.services.IdeeValideeService;

@RestController
@RequestMapping("/api/idees-validees")
public class IdeeValideeController {

    private final IdeeValideeService ideeValideeService;

    public IdeeValideeController(IdeeValideeService ideeValideeService) {
        this.ideeValideeService = ideeValideeService;
    }

    // GET /api/idees-validees
    // ELEVE -> uniquement VALIDEE | ADMIN -> EN_ATTENTE (en premier) puis VALIDEE
    @GetMapping
    public List<IdeeValidee> lister(@SessionAttribute("userId") Long userId) {
        return ideeValideeService.listerPourUtilisateur(userId);
    }

    // POST /api/idees-validees (Admin uniquement)
    // Crée directement une idée avec le statut VALIDEE
    @PostMapping
    public ResponseEntity<IdeeValidee> creer(
            @RequestBody IdeeValidee ideeValidee,
            @SessionAttribute("userId") Long userId) {
        IdeeValidee creee = ideeValideeService.creerDirectementParAdmin(ideeValidee, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(creee);
    }

    // PATCH /api/idees-validees/{id}/valider (Admin uniquement)
    // Passe une idée de EN_ATTENTE à VALIDEE
    @PatchMapping("/{id}/valider")
    public IdeeValidee valider(
            @PathVariable Long id,
            @SessionAttribute("userId") Long userId) {
        return ideeValideeService.valider(id, userId);
    }

    // PUT /api/idees-validees/{id} (Admin uniquement)
    // Modifie titre, description, dates, lieu
    @PutMapping("/{id}")
    public IdeeValidee modifier(
            @PathVariable Long id,
            @RequestBody IdeeValidee modifications,
            @SessionAttribute("userId") Long userId) {
        return ideeValideeService.modifier(id, modifications, userId);
    }

    // DELETE /api/idees-validees/{id} (Admin uniquement)
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> supprimer(
            @PathVariable Long id,
            @SessionAttribute("userId") Long userId) {
        ideeValideeService.supprimer(id, userId);
        return ResponseEntity.noContent().build();
    }

    // POST /api/idees-validees/{id}/image (Admin uniquement)
    // Ajoute ou remplace l'image de l'idée validée
    @PostMapping("/{id}/image")
    public IdeeValidee uploadImage(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile fichier,
            @SessionAttribute("userId") Long userId) throws IOException {
        return ideeValideeService.associerImage(id, fichier, userId);
    }

    // GET /api/idees-validees/{id}/image
    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> getImage(
            @PathVariable Long id,
            @SessionAttribute("userId") Long userId) throws IOException {
        byte[] image = ideeValideeService.recupererImage(id, userId);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .body(image);
    }

    // On gère uniquement IllegalArgumentException pour laisser passer les 403/404
    // de ResponseStatusException
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<String> gererErreurArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }

    // POST /api/idees-validees/transferer-top (Admin uniquement)
    // Déclenche manuellement le transfert des 3 meilleures idées (score > 0) en
    // statut EN_ATTENTE
    @PostMapping("/transferer-top")
    public List<IdeeValidee> transfererTop(@SessionAttribute("userId") Long userId) {
        return ideeValideeService.transfererTop3ParAdmin(userId);
    }
}