package com.ecam.clickup.repositories;

import com.ecam.clickup.models.Reaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReactionRepository extends JpaRepository<Reaction, Long> {
    
    // Vérification de sécurité (un seul émoji par idée)
    Optional<Reaction> findByUtilisateurIdAndIdeeId(Long utilisateurId, Long ideeId);

    // Initialisation de l'interface
    List<Reaction> findByUtilisateurId(Long utilisateurId);



    // La réaction de cet utilisateur sur cette idée (0 ou 1, grâce à la contrainte unique)
    Optional<Reaction> findByIdeeIdAndUtilisateurId(Long ideeId, Long utilisateurId);

    // Compteurs pour plusieurs idées en UNE requête : chaque ligne = [ideeId, type, nombre]
    @Query("""
    SELECT r.idee.id, r.typeEmoji, COUNT(r)
    FROM Reaction r
    WHERE r.idee.id IN :ideeIds
    GROUP BY r.idee.id, r.typeEmoji
    """)
    List<Object[]> compterParIdee(@Param("ideeIds") List<Long> ideeIds);

    // Suppression en cascade (Admin)
    void deleteByIdeeId(Long ideeId);
}