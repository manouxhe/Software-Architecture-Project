package com.ecam.clickup.dto;

import java.time.LocalDateTime;

public record IdeeProfilResponse(
        Long id,
        String titre,
        String description,
        String categorie,
        String anneeConcernee,
        String statut,
        LocalDateTime dateCreation,
        int scoreUp,
        int scoreDown,
        String imageUrl,
        String deleteReason,
        LocalDateTime deleteDate,
        String authorPseudo,
        Integer monVote
) {
}
