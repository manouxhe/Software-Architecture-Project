package com.ecam.clickup.services;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Image;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.IdeeValideeRepository;
import com.ecam.clickup.repositories.ImageRepository;
import com.ecam.clickup.repositories.ReactionRepository;
import com.ecam.clickup.repositories.VoteRepository;

@Service
public class IdeePurgeService {

    private final IdeeRepository ideeRepository;
    private final IdeeValideeRepository ideeValideeRepository;
    private final VoteRepository voteRepository;
    private final ReactionRepository reactionRepository;
    private final ImageRepository imageRepository;

    @Value("${ideas.purge-after-days:30}")
    private long purgeAfterDays;

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    public IdeePurgeService(
            IdeeRepository ideeRepository,
            IdeeValideeRepository ideeValideeRepository,
            VoteRepository voteRepository,
            ReactionRepository reactionRepository,
            ImageRepository imageRepository) {
        this.ideeRepository = ideeRepository;
        this.ideeValideeRepository = ideeValideeRepository;
        this.voteRepository = voteRepository;
        this.reactionRepository = reactionRepository;
        this.imageRepository = imageRepository;
    }

    @Scheduled(cron = "${ideas.purge-cron:0 0 3 * * *}")
    @Transactional
    public int purgerIdeesSupprimeesExpirees() {
        LocalDateTime dateLimite = LocalDateTime.now().minusDays(purgeAfterDays);
        List<Idee> expirees = ideeRepository.findByStatutAndDeleteDateBefore(
                Idee.STATUT_SUPPRIMEE,
                dateLimite);

        if (expirees.isEmpty()) {
            return 0;
        }

        List<String> fichiersASupprimer = new ArrayList<>();

        for (Idee idee : expirees) {
            Long ideeId = idee.getId();

            // Détacher l'éventuelle idée validée (elle reste en base intacte)
            ideeValideeRepository.detacherIdee(ideeId);

            // Repérer les fichiers images qui ne sont PAS réutilisés par une idée
            // validée
            List<Image> images = imageRepository.findByIdeeId(ideeId);
            for (Image img : images) {
                String nomFichier = img.getCheminFichier();
                if (nomFichier != null && !ideeValideeRepository.existsByCheminImage(nomFichier)) {
                    fichiersASupprimer.add(nomFichier);
                }
            }

            // Supprimer en cascade les données liées
            voteRepository.deleteByIdeeId(ideeId);
            reactionRepository.deleteByIdeeId(ideeId);
            imageRepository.deleteByIdeeId(ideeId);

            // Supprimer physiquement l'idée
            ideeRepository.delete(idee);
        }

        // Nettoyage des fichiers sur disque (hors rollback DB si un fichier est déjà
        // absent)
        for (String nomFichier : fichiersASupprimer) {
            try {
                Path chemin = Paths.get(uploadDir).resolve(nomFichier).normalize();
                Files.deleteIfExists(chemin);
            } catch (Exception e) {
                System.err.println("Impossible de supprimer le fichier image " + nomFichier + " : " + e.getMessage());
            }
        }

        System.out.println("Purge automatique : " + expirees.size() + " idée(s) supprimée(s) définitivement.");
        return expirees.size();
    }
}