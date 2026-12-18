package com.ecam.clickup.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.ecam.clickup.exceptions.AccesRefuseException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;

import com.ecam.clickup.client.EmbeddingClient;
import com.ecam.clickup.client.ProfanityClient;
import com.ecam.clickup.dto.IdeeSimilaire;
import com.ecam.clickup.exceptions.IdeesSimilairesException;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.ImageRepository;
import com.ecam.clickup.repositories.ReactionRepository;
import com.ecam.clickup.repositories.VoteRepository;
import com.ecam.clickup.exceptions.LimiteAtteinteException;


@Service
public class IdeeService {

    private static final Map<String, List<String>> FILIERES_PAR_ANNEE = Map.of(
            "BA3", List.of("3BC", "3BE", "3BM", "3BS"),
            "MA1", List.of("4MAU", "4MCO", "4MEM", "4MEO", "4MGA", "4MIN", "4MIS"),
            "MA2", List.of("5MAU", "5MCO", "5MEM", "5MEO", "5MGA", "5MIN", "5MIS"));

    private final IdeeRepository ideeRepository;
    private final UtilisateurService utilisateurService;
    private final ImageRepository imageRepository;
    private final VoteRepository voteRepository;
    private final ReactionRepository reactionRepository;
    private final ReactionService reactionService;
    private final VoteService voteService;
    private final EmbeddingClient embeddingClient;
    private final ProfanityClient profanityClient;
    private final float seuil;
    private final int maxParSemaine;

    public IdeeService(
            IdeeRepository ideeRepository,
            UtilisateurService utilisateurService,
            ImageRepository imageRepository,
            VoteRepository voteRepository,
            ReactionRepository reactionRepository,
            ReactionService reactionService,
            VoteService voteService,
            EmbeddingClient embeddingClient,
            ProfanityClient profanityClient,
            @Value("${ideas.similarity-threshold}") float seuil,
            @Value("${ideas.max-per-week}") int maxParSemaine) {
        this.ideeRepository = ideeRepository;
        this.utilisateurService = utilisateurService;
        this.imageRepository = imageRepository;
        this.voteRepository = voteRepository;
        this.reactionRepository = reactionRepository;
        this.reactionService = reactionService;
        this.voteService = voteService;
        this.embeddingClient = embeddingClient;
        this.profanityClient = profanityClient;
        this.seuil = seuil;
        this.maxParSemaine = maxParSemaine;
    }

    public List<IdeeSimilaire> trouverIdeeSimilaire(String texte) {
        float[] vecteur;
        try {
            vecteur = embeddingClient.embed(texte);
        } catch (RestClientException e) {
            return List.of();
        }
        // comparaison avec les embedddings des idées déjà en base
        List<IdeeSimilaire> resultats = new ArrayList<>();
        for (Idee idee : ideeRepository.findAll()) {
            if (Idee.STATUT_SUPPRIMEE.equals(idee.getStatut()))
                continue;
            if (idee.getEmbedding() == null)
                continue;
            float score = produitScalaire(vecteur, idee.getEmbedding());
            if (score >= seuil) {
                resultats.add(new IdeeSimilaire(idee.getId(), idee.getTitre(), score));
            }
        }
        resultats.sort(Comparator.comparing(IdeeSimilaire::score).reversed());
        return resultats.stream().limit(5).toList();
    }

    private static float produitScalaire(float[] a, float[] b) {
        float somme = 0;
        for (int i = 0; i < a.length; i++) {
            somme += a[i] * b[i];
        }
        return somme;
    }

    private void verifierLimiteIdee(Long userId) {
        if (ideeRepository.countByAuteurIdAndDateCreationAfter(userId,
                LocalDateTime.now().minusDays(7)) >= maxParSemaine) {
            throw new LimiteAtteinteException(
                    "Vous avez atteint la limite de " + maxParSemaine + " idées sur les 7 derniers jours.");
        }
    }



    private void verifierDoublons(Idee idee) {
        List<IdeeSimilaire> similaires = trouverIdeeSimilaire(idee.getTitre());
        if (!similaires.isEmpty()) {
            throw new IdeesSimilairesException(similaires);
        }
    }

    public Idee creer(Idee idee, boolean forcer, Long userId) {
        verifierLimiteIdee(userId);
        String contextePublic = (idee.getAnneeConcernee() != null
                && !idee.getAnneeConcernee().isBlank()
                && !idee.getAnneeConcernee().equals("Tous les élèves"))
                ? "[Public visé : " + idee.getAnneeConcernee() + "] "
                : "";
        ProfanityClient.AnalyseResponse verdict = profanityClient.verifierTexte(
                contextePublic + idee.getTitre() + " " + idee.getDescription());

        if (!Boolean.TRUE.equals(verdict.est_une_idee())) {
            String raison = (verdict.raison() != null && !verdict.raison().isBlank())
                    ? verdict.raison()
                    : "Cette proposition n'a pas été reconnue comme une idée valide.";
            throw new RuntimeException(raison);
        }

        idee.setId(null);
        idee.setStatut("EN_ATTENTE");

        Utilisateur auteur = utilisateurService.getById(userId);
        idee.setAuteur(auteur);

        idee.setScoreUp(0);
        idee.setScoreDown(0);

        if (idee.getAnneeConcernee() == null || idee.getAnneeConcernee().isBlank()) {
            if (verdict.annee() != null && !verdict.annee().isBlank()) {
                idee.setAnneeConcernee(verdict.annee());
            } else {
                idee.setAnneeConcernee("TOUS");
            }
        }

        idee.setDateCreation(LocalDateTime.now());



        if (!forcer) {
            verifierDoublons(idee);
        }

        try {
            idee.setEmbedding(embeddingClient.embed(idee.getTitre()));
        } catch (RestClientException e) {
        }

        return ideeRepository.save(idee);
    }

    // Suppression "logique" : l'idée reste en base avec le statut SUPPRIMEE
    @Transactional
    public void supprimer(Long id, String raison, Long userId) {
        verifierAdmin(userId); // seul un admin peut supprimer (renvoie 403 sinon)

        Idee idee = ideeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Idée introuvable."));

        if (Idee.STATUT_SUPPRIMEE.equals(idee.getStatut())) {
            throw new RuntimeException("Cette idée est déjà supprimée.");
        }

        idee.setStatut(Idee.STATUT_SUPPRIMEE);
        idee.setDeleteReason(raison);
        idee.setDeleteDate(LocalDateTime.now());
        ideeRepository.save(idee);

        // On ne supprime plus les votes, les réactions ni l'image :
        // l'idée doit rester consultable dans l'onglet "Idées supprimées" du profil.
    }

    public List<Idee> findAll() {
        return ideeRepository.findAll();
    }

    public List<Idee> filtrer(String q, String categorie, String annee, String tri, Long userId) {
        annee = vide(annee);
        boolean toutesAnnees = (annee == null);

        List<String> annees = new ArrayList<>();
        if (toutesAnnees) {
            annees.add("");
        } else {
            annees.add(annee);
            annees.addAll(FILIERES_PAR_ANNEE.getOrDefault(annee, List.of()));
            annees.add("Tous les élèves");
            annees.add("TOUS");
        }

        List<Idee> idees = ideeRepository.filtrer(
                vide(q), vide(categorie), toutesAnnees, annees, tri);

        for (Idee idee : idees) {
            if (imageRepository.existsByIdeeId(idee.getId())) {
                idee.setImageUrl("/api/images/" + idee.getId());
            }
        }

        List<Long> ids = idees.stream().map(Idee::getId).toList();
        Map<Long, Map<String, Long>> compteurs = reactionService.compter(ids);
        for (Idee idee : idees) {
            idee.setReactions(compteurs.getOrDefault(idee.getId(), new HashMap<>()));
        }

        if (userId != null) {
            Map<Long, Integer> votes = voteService.mesVotes(userId, ids);
            for (Idee idee : idees) {
                idee.setMonVote(votes.get(idee.getId()));
            }
        }

        return idees;
    }

    private static String vide(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    public List<Idee> findByAuteurId(Long auteurId) {
        List<Idee> idees = ideeRepository.findActiveByAuthor(auteurId);
        List<Long> ids = idees.stream().map(Idee::getId).toList();
        Map<Long, Integer> votes = voteService.mesVotes(auteurId, ids);
        for (Idee idee : idees) {
            idee.setMonVote(votes.get(idee.getId()));
        }
        return idees;
    }

    private void verifierAdmin(Long userId) {
        Utilisateur u = utilisateurService.getById(userId);
        if (!"ADMIN".equals(u.getRole())) {
            throw new AccesRefuseException("Action réservée aux administrateurs.");
        }
    }

    public Idee modifierCategorie(Long id, String categorie, Long userId) {
        verifierAdmin(userId);
        if (categorie == null || categorie.isBlank()) {
            throw new RuntimeException("La catégorie est obligatoire.");
        }
        Idee idee = ideeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Idée introuvable."));
        idee.setCategorie(categorie.trim());
        return ideeRepository.save(idee);
    }

    public Idee modifierAnnee(Long id, String annee, Long userId) {
        verifierAdmin(userId);
        if (annee == null || annee.isBlank()) {
            throw new RuntimeException("L'année est obligatoire.");
        }
        Idee idee = ideeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Idée introuvable."));
        idee.setAnneeConcernee(annee.trim());
        return ideeRepository.save(idee);
    }

    // ADMIN -> every deleted idea | ELEVE -> only their own
    public List<Idee> findDeleted(Long userId) {
        Utilisateur user = utilisateurService.getById(userId);
        if ("ADMIN".equals(user.getRole())) {
            return ideeRepository.findByStatutOrderByDeleteDateDesc(Idee.STATUT_SUPPRIMEE);
        }
        return ideeRepository.findByAuteurIdAndStatutOrderByDeleteDateDesc(userId, Idee.STATUT_SUPPRIMEE);
    }
}
