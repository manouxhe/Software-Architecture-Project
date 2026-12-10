
package com.ecam.clickup.services;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.ecam.clickup.client.ProfanityClient;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Image;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.ImageRepository;

@Service
public class ImageService {

    private final ImageRepository imageRepository;
    private final IdeeRepository ideeRepository;
    private final ProfanityClient profanityClient;

    @Value("${app.upload.dir}")
    private String uploadDir;

    public ImageService(ImageRepository imageRepository,
            IdeeRepository ideeRepository,
            ProfanityClient profanityClient) {
        this.imageRepository = imageRepository;
        this.ideeRepository = ideeRepository;
        this.profanityClient = profanityClient;
    }

    public Image sauvegarderImage(MultipartFile fichier, Long ideeId)
            throws IOException {

        // Vérifier que le fichier existe
        if (fichier == null || fichier.isEmpty()) {
            throw new IllegalArgumentException("Le fichier est vide.");
        }

        // Vérifier qu'il s'agit bien d'une image
        if (fichier.getContentType() == null ||
                !fichier.getContentType().startsWith("image/")) {
            throw new IllegalArgumentException("Le fichier doit être une image.");
        }

        // Vérifier que l'idée existe
        Idee idee = ideeRepository.findById(ideeId)
                .orElseThrow(() -> new IllegalArgumentException("Idée introuvable."));

        ProfanityClient.ImageResponse verdict = profanityClient.verifierImage(
                fichier.getBytes(),
                fichier.getOriginalFilename());

        if (!Boolean.TRUE.equals(verdict.est_decente())) {
            String raison = (verdict.raison() != null && !verdict.raison().isBlank())
                    ? verdict.raison()
                    : "Cette image a été rejetée par la modération (contenu considéré inapproprié).";
            throw new RuntimeException(raison);
        }

        // Créer le dossier s'il n'existe pas
        Path dossier = Paths.get(uploadDir);
        Files.createDirectories(dossier);

        // Générer un nom de fichier unique
        String nomOriginal = fichier.getOriginalFilename();
        String extension = "";

        if (nomOriginal != null && nomOriginal.contains(".")) {
            extension = nomOriginal.substring(nomOriginal.lastIndexOf("."));
        }

        String nomFichier = UUID.randomUUID() + extension;

        // Enregistrer le fichier sur le disque
        Path destination = dossier.resolve(nomFichier);
        fichier.transferTo(destination);

        // Enregistrer les informations dans SQLite
        Image image = new Image();
        image.setCheminFichier(nomFichier);
        image.setIdee(idee);

        return imageRepository.save(image);
    }

    public byte[] recupererImage(Long ideeId) throws IOException {

        Image image = imageRepository.findByIdeeId(ideeId)
                .stream()
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Image introuvable."));

        Path chemin = Paths.get(uploadDir).resolve(image.getCheminFichier());

        return Files.readAllBytes(chemin);
    }

    public String sauvegarderFichierImage(MultipartFile fichier) throws IOException {
        if (fichier == null || fichier.isEmpty()) {
            throw new IllegalArgumentException("Le fichier est vide.");
        }
        if (fichier.getContentType() == null || !fichier.getContentType().startsWith("image/")) {
            throw new IllegalArgumentException("Le fichier doit être une image.");
        }

        Path dossier = Paths.get(uploadDir);
        Files.createDirectories(dossier);

        String nomOriginal = fichier.getOriginalFilename();
        String extension = (nomOriginal != null && nomOriginal.contains("."))
                ? nomOriginal.substring(nomOriginal.lastIndexOf("."))
                : "";

        String nomFichier = UUID.randomUUID() + extension;
        fichier.transferTo(dossier.resolve(nomFichier));

        return nomFichier;
    }

    public byte[] recupererFichierParNom(String nomFichier) throws IOException {
        if (nomFichier == null || nomFichier.isBlank()) {
            throw new IllegalArgumentException("Aucune image associée.");
        }
        Path chemin = Paths.get(uploadDir).resolve(nomFichier);
        if (!Files.exists(chemin)) {
            throw new IllegalArgumentException("Fichier image introuvable.");
        }
        return Files.readAllBytes(chemin);
    }
}
