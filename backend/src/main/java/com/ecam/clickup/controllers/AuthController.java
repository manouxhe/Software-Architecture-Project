package com.ecam.clickup.controllers;

import com.ecam.clickup.dto.LoginRequest;
import com.ecam.clickup.dto.ProfileUpdateRequest;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.services.UtilisateurService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UtilisateurService utilisateurService;

    public AuthController(UtilisateurService utilisateurService) {
        this.utilisateurService = utilisateurService;
    }

    // POST /api/auth/login : vérifie, crée la session, pose le cookie token
    @PostMapping("/login")
    public ResponseEntity<Utilisateur> login(@RequestBody LoginRequest req,
                                             HttpServletRequest request) {
        return utilisateurService.connecter(req.email(), req.motDePasse())
                .map(u -> {
                    request.getSession(true).setAttribute("userId", u.getId());
                    return ResponseEntity.ok(u);
                })
                .orElse(ResponseEntity.status(401).build()); // mauvais identifiants
    }

    // POST /api/auth/logout : destroy the session
    @PostMapping("/logout")
    public void logout(HttpSession session, HttpServletResponse response) {
        session.invalidate();
        // Supprime aussi le cookie dans le navigateur (sinon proxy.ts le voit encore)
        ResponseCookie expired = ResponseCookie.from("token", "")
                .path("/").httpOnly(true).maxAge(0).build();
        response.addHeader(HttpHeaders.SET_COOKIE, expired.toString());
    }

    // GET /api/auth/me : Who am I?
    @GetMapping("/me")
    public Utilisateur me(@SessionAttribute("userId") Long userId) {
        return utilisateurService.getById(userId);
    }

    @PutMapping("/me")
    public Utilisateur updateMe(@SessionAttribute("userId") Long userId,
                                @Valid @RequestBody ProfileUpdateRequest request) {
        return utilisateurService.mettreAJourProfil(userId, request.pseudo(), request.anneeEtudes());
    }
}
