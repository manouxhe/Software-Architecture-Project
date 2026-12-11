package com.ecam.clickup.services;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Reaction;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.ReactionRepository;

@Service
public class ReactionService {

    // Doit correspondre aux clés du front (PostContainer : REACTIONS)
    private static final Set<String> TYPES_AUTORISES = Set.of("like", "love", "light", "party");

    private final ReactionRepository reactionRepository;
    private final IdeeRepository ideeRepository;

    public ReactionService(ReactionRepository reactionRepository, IdeeRepository ideeRepository) {
        this.reactionRepository = reactionRepository;
        this.ideeRepository = ideeRepository;
    }

    /** Ajoute, change ou retire la réaction de l'utilisateur, puis renvoie les compteurs à jour. */
    @Transactional
    public Map<String, Long> reagir(Long ideeId, Utilisateur utilisateur, String type) {
        if (!TYPES_AUTORISES.contains(type)) {
            throw new RuntimeException("Type de réaction inconnu.");
        }
        Idee idee = ideeRepository.findById(ideeId)
                .orElseThrow(() -> new RuntimeException("Idée introuvable."));

        Optional<Reaction> existante =
                reactionRepository.findByIdeeIdAndUtilisateurId(ideeId, utilisateur.getId());

        if (existante.isEmpty()) {
            // Première réaction → on la crée
            Reaction reaction = new Reaction();
            reaction.setIdee(idee);
            reaction.setUtilisateur(utilisateur);
            reaction.setTypeEmoji(type);
            reactionRepository.save(reaction);
        } else if (existante.get().getTypeEmoji().equals(type)) {
            // Même emoji → toggle : on retire
            reactionRepository.delete(existante.get());
        } else {
            // Autre emoji → on remplace
            existante.get().setTypeEmoji(type);
        }

        return compter(List.of(ideeId)).getOrDefault(ideeId, Map.of());
    }

    /** Compteurs de réactions pour une liste d'idées : { ideeId → { "like" → 3, ... } } */
    public Map<Long, Map<String, Long>> compter(List<Long> ideeIds) {
        Map<Long, Map<String, Long>> resultat = new HashMap<>();
        if (ideeIds.isEmpty()) {
            return resultat;   // "IN ()" vide est invalide en SQL
        }
        for (Object[] ligne : reactionRepository.compterParIdee(ideeIds)) {
            Long ideeId = (Long) ligne[0];
            String type = (String) ligne[1];
            Long nombre = (Long) ligne[2];
            resultat.computeIfAbsent(ideeId, k -> new HashMap<>()).put(type, nombre);
        }
        return resultat;
    }
}