package com.ecam.clickup.services;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.ecam.clickup.dto.TransfertTopResponse;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.IdeeValidee;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.IdeeValideeRepository;
import com.ecam.clickup.repositories.ImageRepository;

@Service
public class IdeeValideeService {

    public static final String STATUT_EN_ATTENTE = "EN_ATTENTE";
    public static final String STATUT_VALIDEE = "VALIDEE";

    private final IdeeValideeRepository ideeValideeRepository;
    private final IdeeRepository ideeRepository;
    private final UtilisateurService utilisateurService;
    private final ImageService imageService;
    private final ImageRepository imageRepository;
    private final RapportPdfService rapportPdfService;
    private final EmailService emailService;

    public IdeeValideeService(
            IdeeValideeRepository ideeValideeRepository,
            IdeeRepository ideeRepository,
            UtilisateurService utilisateurService,
            ImageService imageService,
            ImageRepository imageRepository,
            RapportPdfService rapportPdfService,
            EmailService emailService) {
        this.ideeValideeRepository = ideeValideeRepository;
        this.ideeRepository = ideeRepository;
        this.utilisateurService = utilisateurService;
        this.imageService = imageService;
        this.imageRepository = imageRepository;
        this.rapportPdfService = rapportPdfService;
        this.emailService = emailService;
    }

    private boolean estAdmin(Utilisateur utilisateur) {
        return utilisateur != null && "ADMIN".equalsIgnoreCase(utilisateur.getRole());
    }

    private Utilisateur verifierAdmin(Long userId) {
        Utilisateur utilisateur = utilisateurService.getById(userId);
        if (!estAdmin(utilisateur)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé aux administrateurs.");
        }
        return utilisateur;
    }

    private void verifierChamps(IdeeValidee idee) {
        if (idee.getTitre() == null || idee.getTitre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le titre est obligatoire.");
        }
        if (idee.getDescription() == null || idee.getDescription().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La description est obligatoire.");
        }
        if (idee.getDateDebut() != null && idee.getDateFin() != null
                && idee.getDateFin().isBefore(idee.getDateDebut())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La date de fin ne peut pas être antérieure à la date de début.");
        }
        if (idee.getDateDebut() == null && idee.getDateFin() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Impossible de définir une date de fin sans date de début.");
        }
    }

    private IdeeValidee remplirImageUrl(IdeeValidee idee) {
        if (idee.getCheminImage() != null && !idee.getCheminImage().isBlank()) {
            idee.setImageUrl("/api/idees-validees/" + idee.getId() + "/image");
        }
        return idee;
    }

    // Liste adaptée au rôle :
    // - ADMIN : EN_ATTENTE en premier (en gris côté front), puis VALIDEE
    // - ELEVE : uniquement VALIDEE
    public List<IdeeValidee> listerPourUtilisateur(Long userId) {
        Utilisateur utilisateur = utilisateurService.getById(userId);
        List<IdeeValidee> resultat = new ArrayList<>();

        if (estAdmin(utilisateur)) {
            resultat.addAll(ideeValideeRepository.findByStatutOrderByIdDesc(STATUT_EN_ATTENTE));
        }
        resultat.addAll(ideeValideeRepository.findByStatutOrderByDateValidationDesc(STATUT_VALIDEE));

        resultat.forEach(this::remplirImageUrl);
        return resultat;
    }

    // Création directe par l'administration (sans passer par l'urne ->
    // directement VALIDEE)
    public IdeeValidee creerDirectementParAdmin(IdeeValidee donnees, Long adminId) {
        Utilisateur admin = verifierAdmin(adminId);
        verifierChamps(donnees);

        donnees.setId(null);
        donnees.setIdee(null);
        donnees.setStatut(STATUT_VALIDEE);
        donnees.setDateValidation(LocalDateTime.now());
        donnees.setAdmin(admin);

        return remplirImageUrl(ideeValideeRepository.save(donnees));
    }

    // Passer une idée de EN_ATTENTE à VALIDEE
    public IdeeValidee valider(Long id, Long adminId) {
        Utilisateur admin = verifierAdmin(adminId);

        IdeeValidee existante = ideeValideeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Idée introuvable."));

        existante.setStatut(STATUT_VALIDEE);
        existante.setDateValidation(LocalDateTime.now());
        existante.setAdmin(admin);

        return remplirImageUrl(ideeValideeRepository.save(existante));
    }

    // Modifier les informations (titre, description, dates, lieu)
    public IdeeValidee modifier(Long id, IdeeValidee modifications, Long adminId) {
        verifierAdmin(adminId);
        verifierChamps(modifications);

        IdeeValidee existante = ideeValideeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Idée introuvable."));

        existante.setTitre(modifications.getTitre());
        existante.setDescription(modifications.getDescription());
        existante.setDateDebut(modifications.getDateDebut());
        existante.setDateFin(modifications.getDateFin());
        existante.setLieu(modifications.getLieu());

        return remplirImageUrl(ideeValideeRepository.save(existante));
    }

    // Supprimer une idée (en attente ou validée)
    public void supprimer(Long id, Long adminId) {
        verifierAdmin(adminId);

        if (!ideeValideeRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Idée introuvable.");
        }
        ideeValideeRepository.deleteById(id);
    }

    // Associer / remplacer une image sur une idée validée (Admin uniquement)
    public IdeeValidee associerImage(Long id, MultipartFile fichier, Long adminId) throws IOException {
        verifierAdmin(adminId);

        IdeeValidee existante = ideeValideeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Idée introuvable."));

        String nomFichier = imageService.sauvegarderFichierImage(fichier);
        existante.setCheminImage(nomFichier);

        return remplirImageUrl(ideeValideeRepository.save(existante));
    }

    // Récupérer les octets de l'image (un élève ne peut pas voir l'image d'une
    // idée EN_ATTENTE)
    public byte[] recupererImage(Long id, Long userId) throws IOException {
        IdeeValidee existante = ideeValideeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Idée introuvable."));

        if (!STATUT_VALIDEE.equals(existante.getStatut())) {
            verifierAdmin(userId);
        }

        return imageService.recupererFichierParNom(existante.getCheminImage());
    }

    // Prêt pour VoteService : transfère automatiquement une idée de l'urne dès
    // que le score seuil est atteint
    public IdeeValidee transfererDepuisUrne(Idee idee) {
        if (idee == null || idee.getId() == null) {
            throw new IllegalArgumentException("Idée invalide.");
        }
        if (ideeValideeRepository.existsByIdeeId(idee.getId())) {
            return null; // Déjà envoyée à l'administration, on évite le doublon
        }

        IdeeValidee nouvelle = new IdeeValidee();
        nouvelle.setTitre(idee.getTitre());
        nouvelle.setDescription(idee.getDescription());
        nouvelle.setStatut(STATUT_EN_ATTENTE);
        nouvelle.setScoreFinal(idee.getScoreUp() - idee.getScoreDown());
        nouvelle.setIdee(idee);

        // Si l'idée de l'urne avait une image, on reprend son fichier
        imageRepository.findByIdeeId(idee.getId())
                .stream()
                .findFirst()
                .ifPresent(img -> nouvelle.setCheminImage(img.getCheminFichier()));

        return ideeValideeRepository.save(nouvelle);
    }

    // Cœur du transfert : prend au maximum les 3 meilleures idées à score > 0,
    // génère le PDF, passe les idées en SUPPRIMEE dans la table idee, puis envoie
    // l'email
    private TransfertTopResponse executerTransfertTop3() {
        List<Idee> meilleures = ideeRepository.findTopIdeesEligibles(PageRequest.of(0, 3));
        List<IdeeValidee> transferees = new ArrayList<>();
        List<Idee> ideesRetirees = new ArrayList<>();

        for (Idee idee : meilleures) {
            IdeeValidee creee = transfererDepuisUrne(idee);
            if (creee != null) {
                transferees.add(remplirImageUrl(creee));
                ideesRetirees.add(idee);
            }
        }

        // 0 idée éligible -> ni PDF, ni email, ni changement de statut
        if (transferees.isEmpty()) {
            return new TransfertTopResponse(transferees, false, null);
        }

        // 1. Générer le PDF AVANT de passer les idées en SUPPRIMEE
        // pour qu'elles restent comptées dans les statistiques et graphiques de l'urne
        byte[] pdf = null;
        String erreurEmail = null;
        try {
            pdf = rapportPdfService.genererRapportTopIdees(transferees);
        } catch (Exception e) {
            erreurEmail = e.getMessage();
            System.err.println("Erreur lors de la génération du rapport PDF : " + e.getMessage());
        }

        // 2. Passer les idées transférées au statut SUPPRIMEE dans la table idee
        // -> elles disparaissent immédiatement de la page principale (feed)
        LocalDateTime maintenant = LocalDateTime.now();
        for (Idee idee : ideesRetirees) {
            idee.setStatut(Idee.STATUT_SUPPRIMEE);
            idee.setDeleteReason("Sélectionnée dans le Top 3 mensuel");
            idee.setDeleteDate(maintenant);
        }
        ideeRepository.saveAll(ideesRetirees);

        // 3. Envoyer l'email avec le PDF en pièce jointe
        boolean rapportEnvoye = false;
        if (pdf != null) {
            try {
                emailService.envoyerRapportMensuel(transferees, pdf);
                rapportEnvoye = true;
            } catch (Exception e) {
                erreurEmail = e.getMessage();
                System.err.println("Erreur lors de l'envoi du rapport PDF par email : " + e.getMessage());
            }
        }

        return new TransfertTopResponse(transferees, rapportEnvoye, erreurEmail);
    }

    // Automatique : tous les 25 du mois à 00h00 (heure de Bruxelles)
    @Scheduled(cron = "0 0 0 25 * *", zone = "Europe/Brussels")
    public void transfertMensuelAutomatique() {
        TransfertTopResponse resultat = executerTransfertTop3();
        if (resultat.ideesTransferees().isEmpty()) {
            System.out.println("Transfert automatique du 25 : 0 idée éligible, aucun rapport envoyé.");
        } else {
            System.out.println("Transfert automatique du 25 : "
                    + resultat.ideesTransferees().size()
                    + " idée(s) envoyée(s) en attente. Rapport PDF envoyé par email : "
                    + resultat.rapportEnvoye());
        }
    }

    // Manuel : appelé par le bouton Admin dans le frontend (tests /
    // déclenchement anticipé)
    public TransfertTopResponse transfererTop3ParAdmin(Long adminId) {
        verifierAdmin(adminId);
        return executerTransfertTop3();
    }

    // Aperçu PDF basé sur les idées en attente (ou les plus récentes validées si
    // aucune en attente)
    public byte[] genererApercuRapportPdf(Long adminId) {
        verifierAdmin(adminId);

        List<IdeeValidee> candidates = ideeValideeRepository.findByStatutOrderByIdDesc(STATUT_EN_ATTENTE);
        if (candidates.isEmpty()) {
            candidates = ideeValideeRepository.findByStatutOrderByDateValidationDesc(STATUT_VALIDEE);
        }
        if (candidates.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Aucune idée disponible pour générer un aperçu PDF.");
        }

        List<IdeeValidee> top3 = candidates.stream().limit(3).toList();
        return rapportPdfService.genererRapportTopIdees(top3);
    }
}