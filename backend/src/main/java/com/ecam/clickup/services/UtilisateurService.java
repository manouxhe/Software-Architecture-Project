package com.ecam.clickup.services;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.UtilisateurRepository;
import org.springframework.stereotype.Service;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

@Service
public class UtilisateurService {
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

    //connexion (différentre entre connexion en tant qu'admin/eleve)


    //modif d'un utilisateur

    //suppression d'un user -> vérif que l'user existe + que fait-on avec ses idées ?
}