package com.ecam.clickup.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.ecam.clickup.dto.ResultatVote;
import com.ecam.clickup.dto.VoteRequest;
import com.ecam.clickup.services.UtilisateurService;
import com.ecam.clickup.services.VoteService;

@RestController
@RequestMapping("/api/idees/{ideeId}/votes")
public class VoteController {

    private final VoteService voteService;
    private final UtilisateurService utilisateurService;

    public VoteController(VoteService voteService, UtilisateurService utilisateurService) {
        this.voteService = voteService;
        this.utilisateurService = utilisateurService;
    }

    @PostMapping
    public ResultatVote voter(@PathVariable Long ideeId,
                              @RequestBody VoteRequest req,
                              @SessionAttribute("userId") Long userId) {
        return voteService.voter(ideeId, utilisateurService.getById(userId), req.valeur());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> gererErreur(RuntimeException ex) {
        return ResponseEntity.badRequest().body(ex.getMessage());
    }
}