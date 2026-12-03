package com.ecam.clickup.controllers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClientResponseException;

import com.ecam.clickup.dto.IdeeSimilaire;
import com.ecam.clickup.exceptions.IdeesSimilairesException;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.services.IdeeService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/idees")
public class IdeeController {

    private final IdeeService ideeService; // le controller dépend du service

    public IdeeController(IdeeService ideeService) {
        this.ideeService = ideeService;
    }

    @GetMapping
    public List<Idee> getAll() {
        return ideeService.findAll();
    }

    @PostMapping // Création, méthode HTTP POST
    public Idee creation(
            @Valid @RequestBody Idee idee,
            @RequestParam(defaultValue = "false") boolean forcer) { // NOUVEAU

        return ideeService.creer(idee, forcer); // NOUVEAU
        // reçoit la requête et transmet au service, qui vérifie les doublons sauf si forcer = true
    }

    // NOUVEAU : si le service détecte des doublons, on renvoie 409 + la liste au lieu d'une erreur 500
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
}