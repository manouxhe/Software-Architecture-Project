package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Reaction;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.ReactionRepository;
import com.ecam.clickup.services.ReactionService;

/** Réactions emoji : une seule par utilisateur et par idée, types limités à une liste blanche. */
@ExtendWith(MockitoExtension.class)
public class ReactionServiceTest {

    @Mock
    private ReactionRepository reactionRepository;
    @Mock
    private IdeeRepository ideeRepository;
    @InjectMocks
    private ReactionService reactionService;

    private final Utilisateur utilisateur = new Utilisateur();
    {
        utilisateur.setId(3L);
    }

    private Idee idee() {
        Idee idee = new Idee();
        idee.setId(5L);
        return idee;
    }

    private Reaction reaction(String type) {
        Reaction r = new Reaction();
        r.setIdee(idee());
        r.setUtilisateur(utilisateur);
        r.setTypeEmoji(type);
        return r;
    }

    @Test
    void reagir_typeInconnu_doitEtreRefuse() {
        // liste blanche : empêche d'injecter n'importe quelle chaîne en base
        assertThrows(RuntimeException.class, () -> reactionService.reagir(5L, utilisateur, "<script>"));
        assertThrows(RuntimeException.class, () -> reactionService.reagir(5L, utilisateur, "LIKE"));
        verifyNoInteractions(ideeRepository, reactionRepository);
    }

    @Test
    void reagir_ideeIntrouvable_doitLeverException() {
        when(ideeRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> reactionService.reagir(5L, utilisateur, "like"));
        verify(reactionRepository, never()).save(any());
    }

    @Test
    void reagir_premiereReaction_doitLaCreer() {
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee()));
        when(reactionRepository.findByIdeeIdAndUtilisateurId(5L, 3L)).thenReturn(Optional.empty());

        reactionService.reagir(5L, utilisateur, "love");

        ArgumentCaptor<Reaction> captor = ArgumentCaptor.forClass(Reaction.class);
        verify(reactionRepository).save(captor.capture());
        assertEquals("love", captor.getValue().getTypeEmoji());
        assertSame(utilisateur, captor.getValue().getUtilisateur());
    }

    @Test
    void reagir_memeEmoji_doitRetirerLaReaction() {
        Reaction existante = reaction("like");
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee()));
        when(reactionRepository.findByIdeeIdAndUtilisateurId(5L, 3L)).thenReturn(Optional.of(existante));

        reactionService.reagir(5L, utilisateur, "like");

        verify(reactionRepository).delete(existante);
        verify(reactionRepository, never()).save(any());
    }

    @Test
    void reagir_autreEmoji_doitRemplacerSansDoublon() {
        Reaction existante = reaction("like");
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee()));
        when(reactionRepository.findByIdeeIdAndUtilisateurId(5L, 3L)).thenReturn(Optional.of(existante));

        reactionService.reagir(5L, utilisateur, "party");

        assertEquals("party", existante.getTypeEmoji());
        verify(reactionRepository, never()).save(any());
        verify(reactionRepository, never()).delete(any());
    }

    @Test
    void reagir_doitRenvoyerLesCompteursAJour() {
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee()));
        when(reactionRepository.findByIdeeIdAndUtilisateurId(5L, 3L)).thenReturn(Optional.empty());
        List<Object[]> lignes = new ArrayList<>();
        lignes.add(new Object[] { 5L, "like", 3L });
        lignes.add(new Object[] { 5L, "love", 1L });
        when(reactionRepository.compterParIdee(List.of(5L))).thenReturn(lignes);

        Map<String, Long> res = reactionService.reagir(5L, utilisateur, "like");

        assertEquals(Map.of("like", 3L, "love", 1L), res);
    }

    @Test
    void compter_listeVide_neDoitPasInterrogerLaBase() {
        assertTrue(reactionService.compter(List.of()).isEmpty());
        verifyNoInteractions(reactionRepository);
    }

    @Test
    void compter_doitRegrouperParIdee() {
        List<Object[]> lignes = new ArrayList<>();
        lignes.add(new Object[] { 5L, "like", 2L });
        lignes.add(new Object[] { 6L, "light", 4L });
        when(reactionRepository.compterParIdee(List.of(5L, 6L))).thenReturn(lignes);

        Map<Long, Map<String, Long>> res = reactionService.compter(List.of(5L, 6L));

        assertEquals(Map.of("like", 2L), res.get(5L));
        assertEquals(Map.of("light", 4L), res.get(6L));
    }
}
