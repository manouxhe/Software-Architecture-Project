package com.ecam.clickup.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecam.clickup.client.EmbeddingClient;
import com.ecam.clickup.client.ProfanityClient;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.repositories.*;

@ExtendWith(MockitoExtension.class)
class IdeeServiceTest {

    @Mock IdeeRepository ideeRepository;
    @Mock UtilisateurService utilisateurService;
    @Mock ImageRepository imageRepository;
    @Mock VoteRepository voteRepository;
    @Mock ReactionRepository reactionRepository;
    @Mock ReactionService reactionService;
    @Mock VoteService voteService;
    @Mock EmbeddingClient embeddingClient;
    @Mock ProfanityClient profanityClient;

    IdeeService service;

    @BeforeEach
    void setUp() {
        // seuil = 0.55, limite = 5 idées/semaine
        service = new IdeeService(ideeRepository, utilisateurService, imageRepository,
                voteRepository, reactionRepository, reactionService, voteService,
                embeddingClient, profanityClient, 0.55f, 5);
    }

    @Test
    void creer_refuseQuandLaLimiteEstAtteinte() {
        // Arrange : l'utilisateur 1 a déjà publié 5 idées cette semaine
        when(ideeRepository.countByAuteurIdAndDateCreationAfter(eq(1L), any()))
                .thenReturn(5L);

        // Act + Assert : la création lève une exception
        RuntimeException e = assertThrows(RuntimeException.class,
                () -> service.creer(new Idee(), false, 1L));
        assertTrue(e.getMessage().contains("limite"));

        // Le LLM n'a jamais été appelé et rien n'a été sauvegardé
        verifyNoInteractions(profanityClient);
        verify(ideeRepository, never()).save(any());
    }
}