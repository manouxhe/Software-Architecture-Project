package com.ecam.clickup.services;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecam.clickup.dto.ResultatVote;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.models.Vote;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.VoteRepository;

@Service
public class VoteService {

    private final VoteRepository voteRepository;
    private final IdeeRepository ideeRepository;


    public VoteService(VoteRepository voteRepository, IdeeRepository ideeRepository) {
        this.voteRepository = voteRepository;
        this.ideeRepository = ideeRepository;
    }

    @Transactional
    public ResultatVote voter(Long ideeId, Utilisateur utilisateur, int valeur) {
        if (valeur != 1 && valeur != -1) {
            throw new RuntimeException("Un vote vaut +1 ou -1.");
        }
        Idee idee = ideeRepository.findById(ideeId)
                .orElseThrow(() -> new RuntimeException("Idée introuvable."));

        Optional<Vote> existant = voteRepository.findByIdeeIdAndUtilisateurId(ideeId, utilisateur.getId());
        Integer monVote;

        if (existant.isEmpty()) {
            // Premier vote
            Vote vote = new Vote();
            vote.setIdee(idee);
            vote.setUtilisateur(utilisateur);
            vote.setValeur(valeur);
            voteRepository.save(vote);
            appliquer(idee, valeur, +1);
            monVote = valeur;
        } else if (existant.get().getValeur() == valeur) {
            // Même flèche → on annule
            voteRepository.delete(existant.get());
            appliquer(idee, valeur, -1);
            monVote = null;
        } else {
            // Flèche opposée → on change de sens
            appliquer(idee, existant.get().getValeur(), -1);
            existant.get().setValeur(valeur);
            appliquer(idee, valeur, +1);
            monVote = valeur;
        }

        return new ResultatVote(idee.getScoreUp() - idee.getScoreDown(), monVote);
    }

    // Met à jour le compteur dénormalisé de l'idée (scoreUp ou scoreDown)
    private void appliquer(Idee idee, int valeur, int delta) {
        if (valeur == 1) {
            idee.setScoreUp(idee.getScoreUp() + delta);
        } else {
            idee.setScoreDown(idee.getScoreDown() + delta);
        }
    }

    /** { ideeId → +1 ou -1 } pour les idées sur lesquelles l'utilisateur a voté */
    public Map<Long, Integer> mesVotes(Long utilisateurId, List<Long> ideeIds) {
        Map<Long, Integer> resultat = new HashMap<>();
        if (ideeIds.isEmpty()) return resultat;
        for (Vote vote : voteRepository.findByUtilisateurIdAndIdeeIdIn(utilisateurId, ideeIds)) {
            resultat.put(vote.getIdee().getId(), vote.getValeur());
        }
        return resultat;
    }
}