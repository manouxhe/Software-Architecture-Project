package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.UtilisateurRepository;
import com.ecam.clickup.services.UtilisateurService;

/**
 * Sécurité : inscription (hachage, rôle forcé), connexion et mise à jour du profil.
 */
@ExtendWith(MockitoExtension.class)
public class UtilisateurServiceTest {

    @Mock
    private UtilisateurRepository utilisateurRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private UtilisateurService utilisateurService;

    private Utilisateur utilisateur(Long id, String role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setEmail("12345@ecam.be");
        u.setMotDePasse("HASH");
        u.setRole(role);
        u.setPseudo("Ancien");
        return u;
    }

    // ---------- Inscription ----------

    @Test
    void inscrire_doitHacherLeMotDePasse_forcerEleve_etIgnorerLId() {
        Utilisateur nouveau = new Utilisateur();
        nouveau.setId(42L);                 // tentative d'écraser un compte existant
        nouveau.setEmail("12345@ecam.be");
        nouveau.setMotDePasse("secret");
        nouveau.setRole("ADMIN");           // tentative d'élévation de privilège
        when(utilisateurRepository.existsByEmail("12345@ecam.be")).thenReturn(false);
        when(passwordEncoder.encode("secret")).thenReturn("HASH_BCRYPT");
        when(utilisateurRepository.save(any(Utilisateur.class))).thenAnswer(inv -> inv.getArgument(0));

        utilisateurService.inscrire(nouveau);

        ArgumentCaptor<Utilisateur> captor = ArgumentCaptor.forClass(Utilisateur.class);
        verify(utilisateurRepository).save(captor.capture());
        Utilisateur sauvegarde = captor.getValue();
        assertNull(sauvegarde.getId());
        assertEquals("ELEVE", sauvegarde.getRole());
        assertEquals("HASH_BCRYPT", sauvegarde.getMotDePasse());
        assertNotEquals("secret", sauvegarde.getMotDePasse());
    }

    @Test
    void inscrire_emailDejaUtilise_doitRefuserSansSauvegarder() {
        Utilisateur nouveau = new Utilisateur();
        nouveau.setEmail("12345@ecam.be");
        nouveau.setMotDePasse("secret");
        when(utilisateurRepository.existsByEmail("12345@ecam.be")).thenReturn(true);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> utilisateurService.inscrire(nouveau));

        assertTrue(ex.getMessage().startsWith("Email déjà utilisé"));
        verify(utilisateurRepository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    // ---------- Connexion ----------

    @Test
    void connecter_bonMotDePasse_doitRetournerUtilisateur() {
        Utilisateur u = utilisateur(1L, "ELEVE");
        when(utilisateurRepository.findByEmail("12345@ecam.be")).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("secret", "HASH")).thenReturn(true);

        Optional<Utilisateur> res = utilisateurService.connecter("12345@ecam.be", "secret");

        assertTrue(res.isPresent());
        assertSame(u, res.get());
    }

    @Test
    void connecter_mauvaisMotDePasse_doitRetournerVide() {
        when(utilisateurRepository.findByEmail("12345@ecam.be")).thenReturn(Optional.of(utilisateur(1L, "ELEVE")));
        when(passwordEncoder.matches("mauvais", "HASH")).thenReturn(false);

        assertTrue(utilisateurService.connecter("12345@ecam.be", "mauvais").isEmpty());
    }

    @Test
    void connecter_emailInconnu_doitRetournerVideSansComparerDeMotDePasse() {
        when(utilisateurRepository.findByEmail("inconnu@ecam.be")).thenReturn(Optional.empty());

        assertTrue(utilisateurService.connecter("inconnu@ecam.be", "secret").isEmpty());
        verify(passwordEncoder, never()).matches(any(), any());
    }

    @Test
    void getById_inconnu_doitLeverException() {
        when(utilisateurRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> utilisateurService.getById(99L));
    }

    // ---------- Profil ----------

    @Test
    void mettreAJourProfil_doitNormaliserPseudoEtAnnee_sansToucherAuRole() {
        Utilisateur u = utilisateur(1L, "ELEVE");
        when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(u));
        when(utilisateurRepository.existsByPseudoIgnoreCaseAndIdNot("Nouveau", 1L)).thenReturn(false);
        when(utilisateurRepository.save(u)).thenReturn(u);

        Utilisateur res = utilisateurService.mettreAJourProfil(1L, "  Nouveau  ", "ma1");

        assertEquals("Nouveau", res.getPseudo());
        assertEquals("MA1", res.getAnneeEtudes());
        assertEquals("ELEVE", res.getRole());
        assertEquals("HASH", res.getMotDePasse());
    }

    @Test
    void mettreAJourProfil_anneeVide_doitEtreMiseANull() {
        Utilisateur u = utilisateur(1L, "ELEVE");
        u.setAnneeEtudes("BA1");
        when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(u));
        when(utilisateurRepository.existsByPseudoIgnoreCaseAndIdNot("Ancien", 1L)).thenReturn(false);
        when(utilisateurRepository.save(u)).thenReturn(u);

        assertNull(utilisateurService.mettreAJourProfil(1L, "Ancien", "  ").getAnneeEtudes());
    }

    @Test
    void mettreAJourProfil_pseudoDejaPris_doitRenvoyer409() {
        when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(utilisateur(1L, "ELEVE")));
        when(utilisateurRepository.existsByPseudoIgnoreCaseAndIdNot("Pris", 1L)).thenReturn(true);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> utilisateurService.mettreAJourProfil(1L, "Pris", null));

        assertEquals(409, ex.getStatusCode().value());
        verify(utilisateurRepository, never()).save(any());
    }

    @Test
    void mettreAJourProfil_anneeInvalide_doitRenvoyer400() {
        when(utilisateurRepository.findById(1L)).thenReturn(Optional.of(utilisateur(1L, "ELEVE")));
        when(utilisateurRepository.existsByPseudoIgnoreCaseAndIdNot("Ancien", 1L)).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> utilisateurService.mettreAJourProfil(1L, "Ancien", "MA9"));

        assertEquals(400, ex.getStatusCode().value());
        verify(utilisateurRepository, never()).save(any());
    }
}
