package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestClientException;

import com.ecam.clickup.client.EmbeddingClient;
import com.ecam.clickup.client.ProfanityClient;
import com.ecam.clickup.client.ProfanityClient.AnalyseResponse;
import com.ecam.clickup.dto.IdeeSimilaire;
import com.ecam.clickup.exceptions.AccesRefuseException;
import com.ecam.clickup.exceptions.IdeesSimilairesException;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.ImageRepository;
import com.ecam.clickup.repositories.ReactionRepository;
import com.ecam.clickup.repositories.VoteRepository;
import com.ecam.clickup.services.IdeeService;
import com.ecam.clickup.services.ReactionService;
import com.ecam.clickup.services.UtilisateurService;
import com.ecam.clickup.services.VoteService;

/**
 * Publication d'une idée : ordre des contrôles (limite → LLM → doublons → sauvegarde)
 * et détection de similarité.
 */
@ExtendWith(MockitoExtension.class)
public class IdeeServiceCreationTest {

    @Mock
    private IdeeRepository ideeRepository;
    @Mock
    private UtilisateurService utilisateurService;
    @Mock
    private ImageRepository imageRepository;
    @Mock
    private VoteRepository voteRepository;
    @Mock
    private ReactionRepository reactionRepository;
    @Mock
    private ReactionService reactionService;
    @Mock
    private VoteService voteService;
    @Mock
    private EmbeddingClient embeddingClient;
    @Mock
    private ProfanityClient profanityClient;

    private IdeeService ideeService;

    private static final float SEUIL = 0.55f;
    private static final int MAX_PAR_SEMAINE = 5;
    private static final Long USER_ID = 1L;

    @BeforeEach
    void setUp() {
        ideeService = new IdeeService(
                ideeRepository, utilisateurService, imageRepository,
                voteRepository, reactionRepository, reactionService,
                voteService, embeddingClient, profanityClient,
                SEUIL, MAX_PAR_SEMAINE);
    }

    private Idee nouvelleIdee() {
        Idee idee = new Idee();
        idee.setId(123L); // doit être ignoré par le service
        idee.setTitre("Plus de prises");
        idee.setDescription("Dans les auditoires");
        idee.setStatut("VALIDEE"); // doit être écrasé
        idee.setScoreUp(999);      // doit être remis à 0
        return idee;
    }

    private Idee ideeExistante(Long id, String titre, float[] embedding, String statut) {
        Idee idee = new Idee();
        idee.setId(id);
        idee.setTitre(titre);
        idee.setEmbedding(embedding);
        idee.setStatut(statut);
        return idee;
    }

    private static AnalyseResponse verdictOk(String annee) {
        return new AnalyseResponse(true, null, null, annee, false, null);
    }

    private Utilisateur auteur() {
        Utilisateur u = new Utilisateur();
        u.setId(USER_ID);
        u.setRole("ELEVE");
        return u;
    }

    // ---------- Limite de publication ----------

    @Test
    void creer_limiteAtteinte_doitRefuserSansAppelerLeLLMNiLesEmbeddings() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class)))
                .thenReturn((long) MAX_PAR_SEMAINE);

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> ideeService.creer(nouvelleIdee(), false, USER_ID));

        assertEquals("Vous avez atteint la limite de 5 idées sur les 7 derniers jours.", ex.getMessage());
        verifyNoInteractions(profanityClient, embeddingClient);
        verify(ideeRepository, never()).save(any());
    }

    @Test
    void creer_limiteAtteinte_forcerNeContournePasLaLimite() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class)))
                .thenReturn(6L);

        assertThrows(RuntimeException.class, () -> ideeService.creer(nouvelleIdee(), true, USER_ID));
        verify(ideeRepository, never()).save(any());
    }

    // ---------- Modération LLM ----------

    @Test
    void creer_refuseeParLeLLM_doitRenvoyerLaRaisonSansSauvegarder() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class))).thenReturn(0L);
        when(profanityClient.verifierTexte(anyString()))
                .thenReturn(new AnalyseResponse(false, null, null, null, false, "Ce n'est pas une idée."));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> ideeService.creer(nouvelleIdee(), false, USER_ID));

        assertEquals("Ce n'est pas une idée.", ex.getMessage());
        verifyNoInteractions(embeddingClient);
        verify(ideeRepository, never()).save(any());
    }

    @Test
    void creer_LLMIndisponible_verdictNull_doitRefuserAvecMessageParDefaut() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class))).thenReturn(0L);
        when(profanityClient.verifierTexte(anyString()))
                .thenReturn(new AnalyseResponse(null, null, null, null, null, null));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> ideeService.creer(nouvelleIdee(), false, USER_ID));

        assertEquals("Cette proposition n'a pas été reconnue comme une idée valide.", ex.getMessage());
        verify(ideeRepository, never()).save(any());
    }

    @Test
    void creer_publicVise_doitEtreTransmisAuLLM() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class))).thenReturn(0L);
        when(profanityClient.verifierTexte(anyString()))
                .thenReturn(new AnalyseResponse(false, null, null, null, false, "refus"));
        Idee idee = nouvelleIdee();
        idee.setAnneeConcernee("MA1");

        assertThrows(RuntimeException.class, () -> ideeService.creer(idee, false, USER_ID));

        verify(profanityClient).verifierTexte("[Public visé : MA1] Plus de prises Dans les auditoires");
    }

    // ---------- Sauvegarde ----------

    @Test
    void creer_ideeValide_doitInitialiserLesChampsEtStockerLEmbedding() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class))).thenReturn(0L);
        when(profanityClient.verifierTexte(anyString())).thenReturn(verdictOk("MA1"));
        when(utilisateurService.getById(USER_ID)).thenReturn(auteur());
        when(embeddingClient.embed("Plus de prises")).thenReturn(new float[] { 1f, 0f });
        when(ideeRepository.findAll()).thenReturn(List.of(
                ideeExistante(7L, "Sujet sans rapport", new float[] { 0f, 1f }, "EN_ATTENTE")));
        when(ideeRepository.save(any(Idee.class))).thenAnswer(inv -> inv.getArgument(0));

        Idee res = ideeService.creer(nouvelleIdee(), false, USER_ID);

        assertNull(res.getId());
        assertEquals("EN_ATTENTE", res.getStatut());
        assertEquals(USER_ID, res.getAuteur().getId());
        assertEquals(0, res.getScoreUp());
        assertEquals(0, res.getScoreDown());
        assertEquals("MA1", res.getAnneeConcernee()); // déduite par le LLM
        assertNotNull(res.getDateCreation());
        assertArrayEquals(new float[] { 1f, 0f }, res.getEmbedding());
    }

    @Test
    void creer_sansAnneeNiDeductionLLM_doitCiblerTous() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class))).thenReturn(0L);
        when(profanityClient.verifierTexte(anyString())).thenReturn(verdictOk(null));
        when(utilisateurService.getById(USER_ID)).thenReturn(auteur());
        when(embeddingClient.embed(anyString())).thenThrow(new RestClientException("down"));
        when(ideeRepository.save(any(Idee.class))).thenAnswer(inv -> inv.getArgument(0));

        assertEquals("TOUS", ideeService.creer(nouvelleIdee(), false, USER_ID).getAnneeConcernee());
    }

    @Test
    void creer_serviceEmbeddingIndisponible_doitQuandMemeSauvegarder() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class))).thenReturn(0L);
        when(profanityClient.verifierTexte(anyString())).thenReturn(verdictOk(null));
        when(utilisateurService.getById(USER_ID)).thenReturn(auteur());
        when(embeddingClient.embed(anyString())).thenThrow(new RestClientException("Service Python arrêté"));
        when(ideeRepository.save(any(Idee.class))).thenAnswer(inv -> inv.getArgument(0));

        Idee res = ideeService.creer(nouvelleIdee(), false, USER_ID);

        assertNull(res.getEmbedding());
        verify(ideeRepository).save(res);
    }

    // ---------- Doublons ----------

    @Test
    void creer_doublonDetecte_doitLeverIdeesSimilairesSansSauvegarder() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class))).thenReturn(0L);
        when(profanityClient.verifierTexte(anyString())).thenReturn(verdictOk(null));
        when(utilisateurService.getById(USER_ID)).thenReturn(auteur());
        when(embeddingClient.embed("Plus de prises")).thenReturn(new float[] { 1f, 0f });
        when(ideeRepository.findAll()).thenReturn(List.of(
                ideeExistante(7L, "Ajouter des prises", new float[] { 0.9f, 0.1f }, "EN_ATTENTE")));

        IdeesSimilairesException ex = assertThrows(IdeesSimilairesException.class,
                () -> ideeService.creer(nouvelleIdee(), false, USER_ID));

        assertEquals(1, ex.getSimilaires().size());
        assertEquals(7L, ex.getSimilaires().get(0).id());
        verify(ideeRepository, never()).save(any());
    }

    @Test
    void creer_forcer_doitIgnorerLaDetectionDeDoublons() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(USER_ID), any(LocalDateTime.class))).thenReturn(0L);
        when(profanityClient.verifierTexte(anyString())).thenReturn(verdictOk(null));
        when(utilisateurService.getById(USER_ID)).thenReturn(auteur());
        when(embeddingClient.embed("Plus de prises")).thenReturn(new float[] { 1f, 0f });
        when(ideeRepository.save(any(Idee.class))).thenAnswer(inv -> inv.getArgument(0));

        assertNotNull(ideeService.creer(nouvelleIdee(), true, USER_ID));
        verify(ideeRepository, never()).findAll();
    }

    @Test
    void trouverIdeeSimilaire_doitIgnorerSupprimeesEtSansEmbedding_etTrierParScore() {
        when(embeddingClient.embed("Plus de prises")).thenReturn(new float[] { 1f, 0f });
        when(ideeRepository.findAll()).thenReturn(List.of(
                ideeExistante(1L, "Supprimée", new float[] { 1f, 0f }, Idee.STATUT_SUPPRIMEE),
                ideeExistante(2L, "Sans embedding", null, "EN_ATTENTE"),
                ideeExistante(3L, "Proche", new float[] { 0.6f, 0.8f }, "EN_ATTENTE"),
                ideeExistante(4L, "Très proche", new float[] { 0.95f, 0.31f }, null),
                ideeExistante(5L, "Éloignée", new float[] { 0.3f, 0.95f }, "EN_ATTENTE")));

        List<IdeeSimilaire> res = ideeService.trouverIdeeSimilaire("Plus de prises");

        assertEquals(List.of(4L, 3L), res.stream().map(IdeeSimilaire::id).toList());
    }

    @Test
    void trouverIdeeSimilaire_maximumCinqResultats() {
        when(embeddingClient.embed(anyString())).thenReturn(new float[] { 1f });
        List<Idee> existantes = new java.util.ArrayList<>();
        for (long i = 1; i <= 8; i++) {
            existantes.add(ideeExistante(i, "Idée " + i, new float[] { 0.6f + i * 0.01f }, "EN_ATTENTE"));
        }
        when(ideeRepository.findAll()).thenReturn(existantes);

        List<IdeeSimilaire> res = ideeService.trouverIdeeSimilaire("x");

        assertEquals(5, res.size());
        assertEquals(8L, res.get(0).id()); // le plus similaire en premier
    }

    @Test
    void trouverIdeeSimilaire_serviceIndisponible_doitRetournerListeVide() {
        when(embeddingClient.embed(anyString())).thenThrow(new RestClientException("down"));

        assertTrue(ideeService.trouverIdeeSimilaire("x").isEmpty());
        verify(ideeRepository, never()).findAll();
    }

    // ---------- Droits ----------

    @Test
    void modifierCategorie_parEleve_doitLeverAccesRefuse() {
        when(utilisateurService.getById(USER_ID)).thenReturn(auteur());

        assertThrows(AccesRefuseException.class,
                () -> ideeService.modifierCategorie(5L, "Infrastructure", USER_ID));
        verify(ideeRepository, never()).save(any());
    }

    @Test
    void findDeleted_eleve_neVoitQueSesPropresIdees() {
        when(utilisateurService.getById(USER_ID)).thenReturn(auteur());

        ideeService.findDeleted(USER_ID);

        verify(ideeRepository).findByAuteurIdAndStatutOrderByDeleteDateDesc(USER_ID, Idee.STATUT_SUPPRIMEE);
        verify(ideeRepository, never()).findByStatutOrderByDeleteDateDesc(any());
    }

    @Test
    void findDeleted_admin_voitToutesLesIdeesSupprimees() {
        Utilisateur admin = auteur();
        admin.setRole("ADMIN");
        when(utilisateurService.getById(USER_ID)).thenReturn(admin);

        ideeService.findDeleted(USER_ID);

        verify(ideeRepository).findByStatutOrderByDeleteDateDesc(Idee.STATUT_SUPPRIMEE);
        verify(ideeRepository, never()).findByAuteurIdAndStatutOrderByDeleteDateDesc(any(), any());
    }

    @Test
    void supprimer_ideeDejaSupprimee_doitLeverException() {
        Utilisateur admin = auteur();
        admin.setRole("ADMIN");
        when(utilisateurService.getById(USER_ID)).thenReturn(admin);
        Idee idee = ideeExistante(5L, "x", null, Idee.STATUT_SUPPRIMEE);
        when(ideeRepository.findById(5L)).thenReturn(java.util.Optional.of(idee));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> ideeService.supprimer(5L, "Doublon", USER_ID));
        assertEquals("Cette idée est déjà supprimée.", ex.getMessage());
        verify(ideeRepository, never()).save(any());
    }
}
