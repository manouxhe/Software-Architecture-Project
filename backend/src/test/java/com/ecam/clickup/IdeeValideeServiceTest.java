package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.mockito.AdditionalMatchers.aryEq;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import com.ecam.clickup.dto.TransfertTopResponse;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.IdeeValidee;
import com.ecam.clickup.models.Image;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.IdeeValideeRepository;
import com.ecam.clickup.repositories.ImageRepository;
import com.ecam.clickup.services.EmailService;
import com.ecam.clickup.services.IdeeValideeService;
import com.ecam.clickup.services.ImageService;
import com.ecam.clickup.services.RapportPdfService;
import com.ecam.clickup.services.UtilisateurService;

@ExtendWith(MockitoExtension.class)
public class IdeeValideeServiceTest {

    @Mock
    private IdeeValideeRepository ideeValideeRepository;
    @Mock
    private IdeeRepository ideeRepository;
    @Mock
    private UtilisateurService utilisateurService;
    @Mock
    private ImageService imageService;
    @Mock
    private ImageRepository imageRepository;
    @Mock
    private RapportPdfService rapportPdfService;
    @Mock
    private EmailService emailService;
    @InjectMocks
    private IdeeValideeService service;

    private static final Long ADMIN_ID = 1L;
    private static final Long ELEVE_ID = 2L;

    private Utilisateur utilisateur(Long id, String role) {
        Utilisateur u = new Utilisateur();
        u.setId(id);
        u.setRole(role);
        return u;
    }

    private void connecterAdmin() {
        when(utilisateurService.getById(ADMIN_ID)).thenReturn(utilisateur(ADMIN_ID, "ADMIN"));
    }

    private void connecterEleve() {
        when(utilisateurService.getById(ELEVE_ID)).thenReturn(utilisateur(ELEVE_ID, "ELEVE"));
    }

    private IdeeValidee ideeValidee(Long id, String statut) {
        IdeeValidee iv = new IdeeValidee();
        iv.setId(id);
        iv.setTitre("Fontaines à eau");
        iv.setDescription("Installer des fontaines dans chaque bâtiment");
        iv.setStatut(statut);
        return iv;
    }

    private void assertInterdit(Executable action) {
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, action);
        assertEquals(403, ex.getStatusCode().value());
    }

    // ================= Sécurité : actions réservées aux administrateurs =================

    @Test
    void creerDirectement_parEleve_doitRenvoyer403() {
        connecterEleve();
        assertInterdit(() -> service.creerDirectementParAdmin(ideeValidee(null, null), ELEVE_ID));
        verify(ideeValideeRepository, never()).save(any());
    }

    @Test
    void valider_parEleve_doitRenvoyer403() {
        connecterEleve();
        assertInterdit(() -> service.valider(10L, ELEVE_ID));
        verify(ideeValideeRepository, never()).save(any());
    }

    @Test
    void modifier_parEleve_doitRenvoyer403() {
        connecterEleve();
        assertInterdit(() -> service.modifier(10L, ideeValidee(null, null), ELEVE_ID));
        verify(ideeValideeRepository, never()).save(any());
    }

    @Test
    void supprimer_parEleve_doitRenvoyer403() {
        connecterEleve();
        assertInterdit(() -> service.supprimer(10L, ELEVE_ID));
        verify(ideeValideeRepository, never()).deleteById(any());
    }

    @Test
    void associerImage_parEleve_doitRenvoyer403SansEcrireDeFichier() {
        connecterEleve();
        MockMultipartFile fichier = new MockMultipartFile("image", "a.png", "image/png", new byte[] { 1 });
        assertInterdit(() -> service.associerImage(10L, fichier, ELEVE_ID));
        verifyNoInteractions(imageService);
    }

    @Test
    void transfererTop3_parEleve_doitRenvoyer403SansRienEnvoyer() {
        connecterEleve();
        assertInterdit(() -> service.transfererTop3ParAdmin(ELEVE_ID));
        verifyNoInteractions(ideeRepository, rapportPdfService, emailService);
    }

    @Test
    void apercuPdf_parEleve_doitRenvoyer403() {
        connecterEleve();
        assertInterdit(() -> service.genererApercuRapportPdf(ELEVE_ID));
        verifyNoInteractions(rapportPdfService);
    }

    // ================= Sécurité : visibilité selon le rôle =================

    @Test
    void lister_parEleve_neDoitVoirQueLesIdeesValidees() {
        connecterEleve();
        when(ideeValideeRepository.findByStatutOrderByDateValidationDesc("VALIDEE"))
                .thenReturn(List.of(ideeValidee(1L, "VALIDEE")));

        List<IdeeValidee> res = service.listerPourUtilisateur(ELEVE_ID);

        assertEquals(1, res.size());
        assertEquals("VALIDEE", res.get(0).getStatut());
        verify(ideeValideeRepository, never()).findByStatutOrderByIdDesc("EN_ATTENTE");
    }

    @Test
    void lister_parAdmin_doitVoirLesEnAttenteEnPremier() {
        connecterAdmin();
        when(ideeValideeRepository.findByStatutOrderByIdDesc("EN_ATTENTE"))
                .thenReturn(List.of(ideeValidee(2L, "EN_ATTENTE")));
        when(ideeValideeRepository.findByStatutOrderByDateValidationDesc("VALIDEE"))
                .thenReturn(List.of(ideeValidee(1L, "VALIDEE")));

        List<IdeeValidee> res = service.listerPourUtilisateur(ADMIN_ID);

        assertEquals(2, res.size());
        assertEquals("EN_ATTENTE", res.get(0).getStatut());
        assertEquals("VALIDEE", res.get(1).getStatut());
    }

    @Test
    void recupererImage_ideeEnAttente_parEleve_doitRenvoyer403() {
        IdeeValidee enAttente = ideeValidee(10L, "EN_ATTENTE");
        enAttente.setCheminImage("x.png");
        when(ideeValideeRepository.findById(10L)).thenReturn(Optional.of(enAttente));
        connecterEleve();

        assertInterdit(() -> service.recupererImage(10L, ELEVE_ID));
        verifyNoInteractions(imageService);
    }

    @Test
    void recupererImage_ideeValidee_estAccessibleAUnEleve() throws Exception {
        IdeeValidee validee = ideeValidee(10L, "VALIDEE");
        validee.setCheminImage("x.png");
        when(ideeValideeRepository.findById(10L)).thenReturn(Optional.of(validee));
        when(imageService.recupererFichierParNom("x.png")).thenReturn(new byte[] { 9 });

        assertArrayEquals(new byte[] { 9 }, service.recupererImage(10L, ELEVE_ID));
        verifyNoInteractions(utilisateurService); // pas de contrôle de rôle nécessaire
    }

    // ================= Règles métier =================

    @Test
    void creerDirectement_parAdmin_doitForcerValideeEtIgnorerIdEtIdee() {
        connecterAdmin();
        when(ideeValideeRepository.save(any(IdeeValidee.class))).thenAnswer(inv -> inv.getArgument(0));
        IdeeValidee donnees = ideeValidee(99L, "EN_ATTENTE");
        donnees.setIdee(new Idee());

        IdeeValidee res = service.creerDirectementParAdmin(donnees, ADMIN_ID);

        assertNull(res.getId());
        assertNull(res.getIdee());
        assertEquals("VALIDEE", res.getStatut());
        assertNotNull(res.getDateValidation());
        assertEquals(ADMIN_ID, res.getAdmin().getId());
    }

    @Test
    void creerDirectement_titreVide_doitRenvoyer400() {
        connecterAdmin();
        IdeeValidee donnees = ideeValidee(null, null);
        donnees.setTitre("  ");

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.creerDirectementParAdmin(donnees, ADMIN_ID));
        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void modifier_dateFinAvantDateDebut_doitRenvoyer400() {
        connecterAdmin();
        IdeeValidee modifs = ideeValidee(null, null);
        modifs.setDateDebut(LocalDateTime.of(2026, 12, 20, 10, 0));
        modifs.setDateFin(LocalDateTime.of(2026, 12, 19, 10, 0));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.modifier(10L, modifs, ADMIN_ID));
        assertEquals(400, ex.getStatusCode().value());
        verify(ideeValideeRepository, never()).save(any());
    }

    @Test
    void modifier_dateFinSansDateDebut_doitRenvoyer400() {
        connecterAdmin();
        IdeeValidee modifs = ideeValidee(null, null);
        modifs.setDateFin(LocalDateTime.of(2026, 12, 19, 10, 0));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.modifier(10L, modifs, ADMIN_ID));
        assertEquals(400, ex.getStatusCode().value());
    }

    @Test
    void valider_ideeInexistante_doitRenvoyer404() {
        connecterAdmin();
        when(ideeValideeRepository.findById(10L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> service.valider(10L, ADMIN_ID));
        assertEquals(404, ex.getStatusCode().value());
    }

    @Test
    void transfererDepuisUrne_dejaTransferee_doitRetournerNullSansDoublon() {
        Idee idee = new Idee();
        idee.setId(5L);
        when(ideeValideeRepository.existsByIdeeId(5L)).thenReturn(true);

        assertNull(service.transfererDepuisUrne(idee));
        verify(ideeValideeRepository, never()).save(any());
    }

    @Test
    void transfererDepuisUrne_doitCalculerLeScoreEtReprendreLImage() {
        Idee idee = new Idee();
        idee.setId(5L);
        idee.setTitre("Plus de prises");
        idee.setDescription("Dans les auditoires");
        idee.setScoreUp(12);
        idee.setScoreDown(2);
        Image image = new Image();
        image.setCheminFichier("photo.png");
        when(ideeValideeRepository.existsByIdeeId(5L)).thenReturn(false);
        when(imageRepository.findByIdeeId(5L)).thenReturn(List.of(image));
        when(ideeValideeRepository.save(any(IdeeValidee.class))).thenAnswer(inv -> inv.getArgument(0));

        IdeeValidee res = service.transfererDepuisUrne(idee);

        assertEquals("EN_ATTENTE", res.getStatut());
        assertEquals(10, res.getScoreFinal());
        assertEquals("photo.png", res.getCheminImage());
        assertSame(idee, res.getIdee());
    }

    @Test
    void transfererTop3_aucuneIdeeEligible_niPdfNiEmail() {
        connecterAdmin();
        when(ideeRepository.findTopIdeesEligibles(any(Pageable.class))).thenReturn(List.of());

        TransfertTopResponse res = service.transfererTop3ParAdmin(ADMIN_ID);

        assertTrue(res.ideesTransferees().isEmpty());
        assertFalse(res.rapportEnvoye());
        verifyNoInteractions(rapportPdfService, emailService);
    }

    @Test
    void transfererTop3_succes_doitEnvoyerLeRapportEtRetirerLIdeeDuFeed() {
        connecterAdmin();
        Idee idee = new Idee();
        idee.setId(5L);
        idee.setTitre("Plus de prises");
        idee.setScoreUp(8);
        when(ideeRepository.findTopIdeesEligibles(any(Pageable.class))).thenReturn(List.of(idee));
        when(ideeValideeRepository.existsByIdeeId(5L)).thenReturn(false);
        when(ideeValideeRepository.save(any(IdeeValidee.class))).thenAnswer(inv -> inv.getArgument(0));
        when(rapportPdfService.genererRapportTopIdees(anyList())).thenReturn(new byte[] { 1, 2 });

        TransfertTopResponse res = service.transfererTop3ParAdmin(ADMIN_ID);

        assertEquals(1, res.ideesTransferees().size());
        assertTrue(res.rapportEnvoye());
        assertNull(res.erreurEmail());
        assertEquals(Idee.STATUT_SUPPRIMEE, idee.getStatut());
        assertEquals("Sélectionnée dans le Top 3 mensuel", idee.getDeleteReason());
        verify(emailService).envoyerRapportMensuel(anyList(), aryEq(new byte[] { 1, 2 }));
    }

    @Test
    void transfererTop3_echecEmail_doitLeSignalerSansAnnulerLeTransfert() {
        connecterAdmin();
        Idee idee = new Idee();
        idee.setId(5L);
        idee.setScoreUp(3);
        when(ideeRepository.findTopIdeesEligibles(any(Pageable.class))).thenReturn(List.of(idee));
        when(ideeValideeRepository.existsByIdeeId(5L)).thenReturn(false);
        when(ideeValideeRepository.save(any(IdeeValidee.class))).thenAnswer(inv -> inv.getArgument(0));
        when(rapportPdfService.genererRapportTopIdees(anyList())).thenReturn(new byte[] { 1 });
        doThrow(new RuntimeException("SMTP indisponible"))
                .when(emailService).envoyerRapportMensuel(anyList(), any());

        TransfertTopResponse res = service.transfererTop3ParAdmin(ADMIN_ID);

        assertFalse(res.rapportEnvoye());
        assertEquals("SMTP indisponible", res.erreurEmail());
        assertEquals(Idee.STATUT_SUPPRIMEE, idee.getStatut());
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Idee>> captor = ArgumentCaptor.forClass(List.class);
        verify(ideeRepository).saveAll(captor.capture());
        assertEquals(List.of(idee), captor.getValue());
    }
}
