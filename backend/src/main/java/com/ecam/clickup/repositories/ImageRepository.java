package com.ecam.clickup.repositories;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.ecam.clickup.models.Image;

@Repository
public interface ImageRepository extends JpaRepository<Image, Long> {

    // Récupérer les images associées à une idée
    List<Image> findByIdeeId(Long ideeId);

    boolean existsByIdeeId(Long id);

    @Modifying
    @Query("DELETE FROM Image img WHERE img.idee.id = :ideeId")
    void deleteByIdeeId(@Param("ideeId") Long ideeId);
}