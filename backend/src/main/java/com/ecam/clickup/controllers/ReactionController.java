package com.ecam.clickup.controllers;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.SessionAttribute;
import com.ecam.clickup.dto.ReactionRequest;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.services.ReactionService;
import com.ecam.clickup.services.UtilisateurService;

@RestController
@RequestMapping("/api/idees/{ideeId}/reactions")
public class ReactionController {

    private final ReactionService reactionService;
    private final UtilisateurService utilisateurService;

    public ReactionController(ReactionService reactionService, UtilisateurService utilisateurService) {
        this.reactionService = reactionService;
        this.utilisateurService = utilisateurService;
    }

    @PostMapping
    public Map<String, Long> reagir(@PathVariable Long ideeId,
                                    @RequestBody ReactionRequest req,
                                    @SessionAttribute("userId") Long userId) {
        Utilisateur utilisateur = utilisateurService.getById(userId);
        return reactionService.reagir(ideeId, utilisateur, req.type());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> gererErreur(RuntimeException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}