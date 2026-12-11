
package com.ecam.clickup.services;

import java.time.LocalDateTime;
import java.time.Period;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.ecam.clickup.repositories.*;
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

@Service
public class IdeeService {
    private final IdeeRepository ideeRepository;
    private final UtilisateurService utilisateurService;
    private final ImageRepository imageRepository;
    private final VoteRepository voteRepository;
    private final ReactionRepository reactionRepository;
    private final EmbeddingClient embeddingClient;
    private final float seuil;
    private final int maxParSemaine;
    private final ProfanityClient profanityClient;

    public IdeeService(
            IdeeRepository ideeRepository,
            UtilisateurService utilisateurService, ImageRepository imageRepository, VoteRepository voteRepository, ReactionRepository reactionRepository,
            EmbeddingClient embeddingClient,
            ProfanityClient profanityClient,
            @Value("${ideas.similarity-threshold}") float seuil,
            @Value("${ideas.max-per-week}") int maxParSemaine) {
        this.ideeRepository = ideeRepository;
        this.utilisateurService = utilisateurService;
        this.imageRepository = imageRepository;
        this.voteRepository = voteRepository;
        this.reactionRepository = reactionRepository;
        this.embeddingClient = embeddingClient;
        this.profanityClient = profanityClient;
        this.seuil = seuil;
        this.maxParSemaine = maxParSemaine;
    }

    public List<IdeeSimilaire> trouverIdeeSimilaire(String texte) {
        // 1) on demande le vecteur de noter idée à Python
        float[] vecteur; // création d'une liste de float pour représenter l'embedding du texte
        try {
            vecteur = embeddingClient.embed(texte);
        } catch (RestClientException e) {
            return List.of(); // si on ne reeçoit pas de réponse de embed on renvoit ue liste vide -> aucune
                              // idée similaire et on publie tant pis
        }
        // comparaison avec les embedddings des idées déjà en base
        List<IdeeSimilaire> resultats = new ArrayList<>();
        for (Idee idee : ideeRepository.findAll()) {
            if (idee.getEmbedding() == null)
                continue; // si une idée n'a aps d'embeddings on l'ignore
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

    // Vérifier qu'un utilisateur n'envoie pas X idees par semaine -> à discuter pr
    // le moment la limite est à 10
    // par quoi remplacer LocalDateTime
    private void verifierLimiteIdee(Idee idee) {

        if (ideeRepository.countByAuteurIdAndDateCreationAfter(idee.getAuteur().getId(),
                LocalDateTime.now().minus(Period.ofDays(7))) >= maxParSemaine) {
            throw new RuntimeException(
                    "Le nombre limite d'idées envoyées au cours des 7 derniers jours est dépassée. ");
        }
    }

    // Vérifie qu'il n'existe pas déjà des idées similaires → sinon on bloque et on
    // renvoie la liste
    private void verifierDoublons(Idee idee) {
        List<IdeeSimilaire> similaires = trouverIdeeSimilaire(idee.getTitre());
        if (!similaires.isEmpty()) {
            throw new IdeesSimilairesException(similaires);
        }
    }

    // Création d'une idée
    public Idee creer(Idee idee, boolean forcer, Long auteurId) {
        // prepare le contexte du public vise et la filiere
        String contextePublic = (idee.getAnneeConcernee() != null
                && !idee.getAnneeConcernee().isBlank()
                && !idee.getAnneeConcernee().equals("Tous les élèves"))
                        ? "[Public visé : " + idee.getAnneeConcernee() + "] "
                        : "";
        // Appel au service LLM
        ProfanityClient.AnalyseResponse verdict = profanityClient.verifierTexte(
                contextePublic + idee.getTitre() + " " + idee.getDescription());

        // blocage si rejjeet de l idee ou serveur indisponible
        if (!Boolean.TRUE.equals(verdict.est_une_idee())) {
            String raison = (verdict.raison() != null && !verdict.raison().isBlank())
                    ? verdict.raison()
                    : "Cette proposition n'a pas été reconnue comme une idée valide.";
            throw new RuntimeException(raison);
        }

        idee.setId(null);
        idee.setStatut("EN_ATTENTE");

        Utilisateur auteur = utilisateurService.getById(auteurId);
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

        verifierLimiteIdee(idee);

        /*
         * Vérification des doublons : au premier essai (forcer = false), on bloque si
         * des idées similaires existent.
         * L'exception remonte au Controller, qui renvoie la liste au front (react)
         * Si l'étudiant choisit "Publier quand même" le front renvoie la requête avec
         * forcer = true
         * et on saute la vérification
         */
        if (!forcer) { // ← nouveau
            verifierDoublons(idee);
        }

        try {
            idee.setEmbedding(embeddingClient.embed(idee.getTitre()));
        } catch (RestClientException e) {
            // Python en panne → on enregistre quand même, sans vecteur (embedding = null)
        }

        return ideeRepository.save(idee);
    }


    //Transactional garantit que tout soit suppprimé ou rien si ça plante
    @Transactional
    public void supprimer(Long id, String raison) {
        Idee idee = ideeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Idée introuvable."));

        voteRepository.deleteByIdeeId(id);
        reactionRepository.deleteByIdeeId(id);
        imageRepository.deleteByIdeeId(id);
        ideeRepository.delete(idee);
    }

    public List<Idee> findAll() {
        return ideeRepository.findAll();
    }

    private static final Map<String, List<String>> FILIERES_PAR_ANNEE = Map.of(
            "BA3", List.of("3BC", "3BE", "3BM", "3BS"),
            "MA1", List.of("4MAU", "4MCO", "4MEM", "4MEO", "4MGA", "4MIN", "4MIS"),
            "MA2", List.of("5MAU", "5MCO", "5MEM", "5MEO", "5MGA", "5MIN", "5MIS"));

    public List<Idee> filtrer(String q, String categorie, String annee, String tri) {
        annee = vide(annee);
        boolean toutesAnnees = (annee == null);

        // Valeurs acceptées pour l'année : l'année elle-même, ses filières, et les idées pour tous
        List<String> annees = new ArrayList<>();
        if (toutesAnnees) {
            annees.add("");   // jamais utilisée, mais SQL refuse un "IN ()" vide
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
        return idees;
    }

    private static String vide(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    public List<Idee> findByAuteurId(Long auteurId) {
        return ideeRepository.findByAuteurIdOrderByDateCreationDesc(auteurId);
    }
}
