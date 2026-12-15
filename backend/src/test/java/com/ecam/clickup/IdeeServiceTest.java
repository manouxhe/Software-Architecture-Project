package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecam.clickup.client.EmbeddingClient;
import com.ecam.clickup.client.ProfanityClient;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.ImageRepository;
import com.ecam.clickup.repositories.ReactionRepository;
import com.ecam.clickup.repositories.VoteRepository;
import com.ecam.clickup.services.IdeeService;
import com.ecam.clickup.services.ReactionService;
import com.ecam.clickup.services.UtilisateurService;
import com.ecam.clickup.services.VoteService;
import com.ecam.clickup.exceptions.AccesRefuseException;
import com.ecam.clickup.models.Utilisateur;

@ExtendWith(MockitoExtension.class)
public class IdeeServiceTest {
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

    @BeforeEach
    void setUp() {
        ideeService = new IdeeService(
                ideeRepository, utilisateurService, imageRepository,
                voteRepository, reactionRepository, reactionService,
                voteService, embeddingClient, profanityClient,
                0.85f, 3);
    }

    private Utilisateur userWithRole(String role) {
        Utilisateur user = new Utilisateur();
        user.setId(1L);
        user.setRole(role);
        return user;
    }

    @Test
    void supprimer_existingIdea_softDeletes() {
        when(utilisateurService.getById(1L)).thenReturn(userWithRole("ADMIN"));
        Idee idee = new Idee();
        idee.setId(5L);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee));

        ideeService.supprimer(5L, "Doublon", 1L);

        assertEquals(Idee.STATUT_SUPPRIMEE, idee.getStatut());
        assertEquals("Doublon", idee.getDeleteReason());
        assertNotNull(idee.getDeleteDate());
        verify(ideeRepository).save(idee);
        verify(ideeRepository, never()).delete(any());
        verifyNoInteractions(voteRepository, reactionRepository, imageRepository);
    }

    @Test
    void supprimer_notAdmin_throwsAccessDenied() {
        when(utilisateurService.getById(1L)).thenReturn(userWithRole("ELEVE"));

        assertThrows(AccesRefuseException.class, () -> ideeService.supprimer(5L, "Doublon", 1L));
        verify(ideeRepository, never()).save(any());
    }

    @Test
    void supprimer_ideaNotFound_throwsException() {
        when(utilisateurService.getById(1L)).thenReturn(userWithRole("ADMIN"));
        when(ideeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> ideeService.supprimer(99L, "Doublon", 1L));
    }
}
