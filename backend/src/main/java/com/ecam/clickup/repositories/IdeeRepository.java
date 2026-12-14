package com.ecam.clickup.repositories;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.ecam.clickup.models.Idee;

@Repository
public interface IdeeRepository extends JpaRepository<Idee, Long> {

    // Feed: search + filters, deleted ideas excluded
    @Query("""
    SELECT i FROM Idee i
    WHERE (i.statut IS NULL OR i.statut <> 'SUPPRIMEE')
      AND (:q IS NULL
           OR LOWER(i.titre) LIKE LOWER(CONCAT('%', :q, '%'))
           OR LOWER(i.description) LIKE LOWER(CONCAT('%', :q, '%')))
      AND (:categorie IS NULL OR i.categorie = :categorie)
      AND (:toutesAnnees = true OR i.anneeConcernee IN :annees)
    ORDER BY
      CASE WHEN :tri = 'recent' THEN i.dateCreation ELSE NULL END DESC,
      (i.scoreUp - i.scoreDown) DESC,
      i.dateCreation DESC
    """)
    List<Idee> filtrer(@Param("q") String q,
                       @Param("categorie") String categorie,
                       @Param("toutesAnnees") boolean toutesAnnees,
                       @Param("annees") List<String> annees,
                       @Param("tri") String tri);

    List<Idee> findByAuteurIdOrderByDateCreationDesc(Long auteurId);

    // Profile "My published ideas": author's ideas that are not deleted
    @Query("""
    SELECT i FROM Idee i
    WHERE i.auteur.id = :authorId
      AND (i.statut IS NULL OR i.statut <> 'SUPPRIMEE')
    ORDER BY i.dateCreation DESC
    """)
    List<Idee> findActiveByAuthor(@Param("authorId") Long authorId);

    // Admin view: every deleted idea, most recent deletion first
    List<Idee> findByStatutOrderByDeleteDateDesc(String statut);

    // Student view: only the student's own deleted ideas
    List<Idee> findByAuteurIdAndStatutOrderByDeleteDateDesc(Long auteurId, String statut);

    // PDF report statistics: every idea except deleted ones
    @Query("SELECT i FROM Idee i WHERE i.statut IS NULL OR i.statut <> 'SUPPRIMEE'")
    List<Idee> findAllNotDeleted();

    // Sorted by score (scoreUp - scoreDown), deleted ideas excluded

    @Query("SELECT i FROM Idee i WHERE (i.statut IS NULL OR i.statut <> 'SUPPRIMEE') ORDER BY (i.scoreUp - i.scoreDown) DESC")
    Page<Idee> findAllTrieesParScore(Pageable pageable);

    @Query("SELECT i FROM Idee i WHERE (i.statut IS NULL OR i.statut <> 'SUPPRIMEE') AND i.categorie = :categorie ORDER BY (i.scoreUp - i.scoreDown) DESC")
    Page<Idee> findByCategorieTrieesParScore(@Param("categorie") String categorie, Pageable pageable);

    @Query("SELECT i FROM Idee i WHERE (i.statut IS NULL OR i.statut <> 'SUPPRIMEE') AND i.anneeConcernee = :annee ORDER BY (i.scoreUp - i.scoreDown) DESC")
    Page<Idee> findByAnneeTrieesParScore(@Param("annee") String annee, Pageable pageable);

    @Query("SELECT i FROM Idee i WHERE (i.statut IS NULL OR i.statut <> 'SUPPRIMEE') AND i.categorie = :categorie AND i.anneeConcernee = :annee ORDER BY (i.scoreUp - i.scoreDown) DESC")
    Page<Idee> findByCategorieAndAnneeTrieesParScore(@Param("categorie") String categorie,
                                                     @Param("annee") String annee,
                                                     Pageable pageable);

    // Weekly limit: deleted ideas still count, so the limit cannot be bypassed
    long countByAuteurIdAndDateCreationAfter(Long auteurId, LocalDateTime dateLimite);

    List<Idee> findByCategorieAndDateCreationAfter(String categorie, LocalDateTime dateLimite);

    // PDF: top ideas over a period
    @Query("SELECT i FROM Idee i WHERE (i.statut IS NULL OR i.statut <> 'SUPPRIMEE') AND i.dateCreation >= :dateDebut ORDER BY (i.scoreUp - i.scoreDown) DESC")
    List<Idee> findTopIdeesPourRapportPdf(@Param("dateDebut") LocalDateTime dateDebut, Pageable pageable);

    // Monthly transfer: positive score, not deleted, not already sent to the administration
    @Query("""
                SELECT i FROM Idee i
                WHERE (i.statut IS NULL OR i.statut <> 'SUPPRIMEE')
                  AND (i.scoreUp - i.scoreDown) > 0
                  AND NOT EXISTS (SELECT 1 FROM IdeeValidee iv WHERE iv.idee.id = i.id)
                ORDER BY (i.scoreUp - i.scoreDown) DESC
            """)
    List<Idee> findTopIdeesEligibles(Pageable pageable);
}