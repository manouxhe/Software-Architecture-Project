package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.IdeeValidee;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.services.ImageService;
import com.ecam.clickup.services.RapportPdfService;

@ExtendWith(MockitoExtension.class)
public class RapportPdfServiceTest {
    // on crée de faux objets
    @Mock
    private IdeeRepository ideeRepository;
    @Mock
    private ImageService imageService;
    // on crée l'instance et on lui injecte les mocks
    @InjectMocks
    private RapportPdfService rapportPdfService;

    @Test
    void genererRapportTopIdees_listeVide_doit_LeverException() {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> rapportPdfService.genererRapportTopIdees(Collections.emptyList()));
        assertEquals("Aucune idée à inclure dans le rapport PDF.", exception.getMessage());
        verifyNoInteractions(ideeRepository);
    }

    @Test
    void genererRapportTopIdees_donneesValides_doit_GenererPdfValide() {
        Utilisateur auteur = new Utilisateur();
        auteur.setPseudo("Etudiant42");

        Idee idee1 = new Idee();
        idee1.setTitre("Ajouter des prises électriques dans les locaux");
        idee1.setDescription("Il manque des prises sur les tables du fond.");
        idee1.setCategorie("Infrastructure");
        idee1.setAnneeConcernee("MA1");
        idee1.setScoreUp(25);
        idee1.setScoreDown(3);
        idee1.setDateCreation(LocalDateTime.of(2026, 12, 10, 14, 30));
        idee1.setAuteur(auteur);

        IdeeValidee validee = new IdeeValidee();
        validee.setTitre(idee1.getTitre());
        validee.setDescription(idee1.getDescription());
        validee.setScoreFinal(22);
        validee.setIdee(idee1);

        when(ideeRepository.findAllNotDeleted()).thenReturn(List.of(idee1));
        byte[] pdfBytes = rapportPdfService.genererRapportTopIdees(List.of(validee));
        // vérification
        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 0, "Le PDF généré ne doit pas être vide");
        String signaturePdf = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertEquals("%PDF-", signaturePdf);
        verify(ideeRepository, times(1)).findAllNotDeleted();
    }
}
