package com.ecam.clickup.services;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.Locale;
import java.util.Set;

@Service
public class UtilisateurService {
    private static final Set<String> ANNEES_ETUDES = Set.of("BA1", "BA2", "BA3", "MA1", "MA2");

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurService(UtilisateurRepository utilisateurRepository,
                              PasswordEncoder passwordEncoder) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
    }

    //verifier que l'email n'est pas déjà utilisé
    private void verifierEmailUnique(String email) {
        if (utilisateurRepository.existsByEmail(email)) {
            throw new RuntimeException("Email déjà utilisé : " + email);
        }
    }

    //inscription -> le format n'est pas checké ici mais directement via @Email dans le model
    public Utilisateur inscrire(Utilisateur utilisateur) {
        verifierEmailUnique(utilisateur.getEmail());
        utilisateur.setId(null);
        utilisateur.setRole("ELEVE");
        utilisateur.setMotDePasse(passwordEncoder.encode(utilisateur.getMotDePasse())); // HASH
        return utilisateurRepository.save(utilisateur);
    }

    // Return user if mail + password are OK, null if not
    public Optional<Utilisateur> connecter(String email, String motDePasse) {
        return utilisateurRepository.findByEmail(email)
                .filter(u -> passwordEncoder.matches(motDePasse, u.getMotDePasse()));
    }




    //recherche d'un utilisateur
    public Utilisateur getById(Long id) {
        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Utilisateur introuvable : " + id));
    }

    public Utilisateur mettreAJourProfil(Long userId, String pseudo, String anneeEtudes) {
        Utilisateur utilisateur = getById(userId);
        String pseudoNormalise = pseudo.trim();
        if (utilisateurRepository.existsByPseudoIgnoreCaseAndIdNot(pseudoNormalise, userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ce pseudonyme est déjà utilisé.");
        }

        String anneeNormalisee = anneeEtudes == null || anneeEtudes.isBlank()
                ? null
                : anneeEtudes.trim().toUpperCase(Locale.ROOT);
        if (anneeNormalisee != null && !ANNEES_ETUDES.contains(anneeNormalisee)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Année d'études invalide.");
        }

        utilisateur.setPseudo(pseudoNormalise);
        utilisateur.setAnneeEtudes(anneeNormalisee);
        return utilisateurRepository.save(utilisateur);
    }

    //connexion (différentre entre connexion en tant qu'admin/eleve)


    //modif d'un utilisateur

    //suppression d'un user -> vérif que l'user existe + que fait-on avec ses idées ?
}
