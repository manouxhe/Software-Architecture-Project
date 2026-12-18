package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecam.clickup.dto.ResultatVote;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.models.Vote;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.VoteRepository;
import com.ecam.clickup.services.VoteService;

/** Vote +1 / -1 : un seul vote par utilisateur et par idée, avec annulation et changement de sens. */
@ExtendWith(MockitoExtension.class)
public class VoteServiceTest {

    @Mock
    private VoteRepository voteRepository;
    @Mock
    private IdeeRepository ideeRepository;
    @InjectMocks
    private VoteService voteService;

    private final Utilisateur utilisateur = new Utilisateur();
    {
        utilisateur.setId(3L);
    }

    private Idee idee(int up, int down) {
        Idee idee = new Idee();
        idee.setId(5L);
        idee.setScoreUp(up);
        idee.setScoreDown(down);
        return idee;
    }

    private Vote vote(Idee idee, int valeur) {
        Vote v = new Vote();
        v.setIdee(idee);
        v.setUtilisateur(utilisateur);
        v.setValeur(valeur);
        return v;
    }

    @Test
    void voter_valeurInvalide_doitEtreRefusee() {
        assertThrows(RuntimeException.class, () -> voteService.voter(5L, utilisateur, 2));
        assertThrows(RuntimeException.class, () -> voteService.voter(5L, utilisateur, 0));
        verifyNoInteractions(ideeRepository, voteRepository);
    }

    @Test
    void voter_ideeIntrouvable_doitLeverException() {
        when(ideeRepository.findById(5L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> voteService.voter(5L, utilisateur, 1));
        verify(voteRepository, never()).save(any());
    }

    @Test
    void voter_premierVote_doitCreerLeVoteEtIncrementerLeScore() {
        Idee idee = idee(4, 1);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee));
        when(voteRepository.findByIdeeIdAndUtilisateurId(5L, 3L)).thenReturn(Optional.empty());

        ResultatVote res = voteService.voter(5L, utilisateur, 1);

        ArgumentCaptor<Vote> captor = ArgumentCaptor.forClass(Vote.class);
        verify(voteRepository).save(captor.capture());
        assertEquals(1, captor.getValue().getValeur());
        assertSame(utilisateur, captor.getValue().getUtilisateur());
        assertEquals(5, idee.getScoreUp());
        assertEquals(4, res.score());
        assertEquals(1, res.monVote());
    }

    @Test
    void voter_memeFleche_doitAnnulerLeVote() {
        Idee idee = idee(5, 1);
        Vote existant = vote(idee, 1);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee));
        when(voteRepository.findByIdeeIdAndUtilisateurId(5L, 3L)).thenReturn(Optional.of(existant));

        ResultatVote res = voteService.voter(5L, utilisateur, 1);

        verify(voteRepository).delete(existant);
        assertEquals(4, idee.getScoreUp());
        assertEquals(3, res.score());
        assertNull(res.monVote());
    }

    @Test
    void voter_flecheOpposee_doitChangerDeSensSansCreerDeSecondVote() {
        Idee idee = idee(5, 1);
        Vote existant = vote(idee, 1);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee));
        when(voteRepository.findByIdeeIdAndUtilisateurId(5L, 3L)).thenReturn(Optional.of(existant));

        ResultatVote res = voteService.voter(5L, utilisateur, -1);

        assertEquals(-1, existant.getValeur());
        assertEquals(4, idee.getScoreUp());
        assertEquals(2, idee.getScoreDown());
        assertEquals(2, res.score());
        assertEquals(-1, res.monVote());
        verify(voteRepository, never()).save(any());
        verify(voteRepository, never()).delete(any());
    }

    @Test
    void voter_75VotesNegatifsNeSupprimePasEncoreIdee() {
        Idee idee = idee(0, 74);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee));
        when(voteRepository.findByIdeeIdAndUtilisateurId(5L, 3L)).thenReturn(Optional.empty());

        ResultatVote res = voteService.voter(5L, utilisateur, -1);

        assertEquals(75, idee.getScoreDown());
        assertNotEquals(Idee.STATUT_SUPPRIMEE, idee.getStatut());
        assertEquals(-75, res.score());
        verify(ideeRepository, never()).save(any(Idee.class));
    }

    @Test
    void voter_76emeVoteNegatifSupprimeIdeeEtEnregistreRaison() {
        Idee idee = idee(0, 75);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee));
        when(voteRepository.findByIdeeIdAndUtilisateurId(5L, 3L)).thenReturn(Optional.empty());

        ResultatVote res = voteService.voter(5L, utilisateur, -1);

        assertEquals(76, idee.getScoreDown());
        assertEquals(Idee.STATUT_SUPPRIMEE, idee.getStatut());
        assertTrue(idee.getDeleteReason().contains("75"));
        assertNotNull(idee.getDeleteDate());
        assertEquals(-76, res.score());
        assertEquals(-1, res.monVote());
        verify(ideeRepository).save(idee);
    }

    @Test
    void voter_ideeDejaSupprimee_doitRefuserLeVote() {
        Idee idee = idee(0, 76);
        idee.setStatut(Idee.STATUT_SUPPRIMEE);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee));

        assertThrows(RuntimeException.class, () -> voteService.voter(5L, utilisateur, -1));

        verifyNoInteractions(voteRepository);
        verify(ideeRepository, never()).save(any(Idee.class));
    }

    @Test
    void mesVotes_listeVide_neDoitPasInterrogerLaBase() {
        assertTrue(voteService.mesVotes(3L, List.of()).isEmpty());
        verifyNoInteractions(voteRepository);
    }

    @Test
    void mesVotes_doitAssocierChaqueIdeeASonVote() {
        Idee a = idee(0, 0);
        Idee b = idee(0, 0);
        b.setId(6L);
        when(voteRepository.findByUtilisateurIdAndIdeeIdIn(3L, List.of(5L, 6L, 7L)))
                .thenReturn(List.of(vote(a, 1), vote(b, -1)));

        Map<Long, Integer> res = voteService.mesVotes(3L, List.of(5L, 6L, 7L));

        assertEquals(Map.of(5L, 1, 6L, -1), res);
    }
}
