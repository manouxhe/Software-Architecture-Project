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

    @Test
    void creer_limiteHebdomadaireAtteinte_doitLeverException() {
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(1L), any(LocalDateTime.class)))
                .thenReturn(3L); // on simule avoir deja trois idees postées
        Idee nouvelle = new Idee();
        nouvelle.setTitre("Une 4e idée");
        // on vérifie qu on est une interromption car on dépasse la limite
        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> ideeService.creer(nouvelle, false, 1L));

        assertTrue(ex.getMessage().contains("limite de 3 idées"));
        verifyNoInteractions(profanityClient, embeddingClient); // on s'assure que le code ne continue pas son chemin
    }

    @Test
    void supprimer_ideeExistante() {
        Idee idee = new Idee();
        idee.setId(5L);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee)); // on simule une idée dans la DB
        // on simule une suppression
        ideeService.supprimer(5L, "Doublon", 1L);
        // on vérifie que ces dépendences sont aussi supprimées
        verify(voteRepository).deleteByIdeeId(5L);
        verify(reactionRepository).deleteByIdeeId(5L);
        verify(imageRepository).deleteByIdeeId(5L);
        verify(ideeRepository).delete(idee);
    }

    @Test
    void supprimer_ideeIntrouvable_doitLeverException() {
        // on simule le fait de supprimer une idée non existente
        when(ideeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> ideeService.supprimer(99L, "Doublon", 1L));
    }
}
