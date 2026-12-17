package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import com.ecam.clickup.client.ProfanityClient;
import com.ecam.clickup.client.ProfanityClient.ImageResponse;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Image;
import com.ecam.clickup.repositories.IdeeRepository;
import com.ecam.clickup.repositories.ImageRepository;
import com.ecam.clickup.services.ImageService;

/**
 * Upload d'images : contrôle du type, modération par le LLM avant toute écriture sur disque,
 * et nom de fichier généré côté serveur.
 */
@ExtendWith(MockitoExtension.class)
public class ImageServiceTest {

    @Mock
    private ImageRepository imageRepository;
    @Mock
    private IdeeRepository ideeRepository;
    @Mock
    private ProfanityClient profanityClient;
    @InjectMocks
    private ImageService imageService;

    @TempDir
    Path dossierUpload;

    private final byte[] contenu = new byte[] { (byte) 0x89, 'P', 'N', 'G' };

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(imageService, "uploadDir", dossierUpload.toString());
    }

    private long nombreDeFichiers() throws Exception {
        try (var flux = Files.list(dossierUpload)) {
            return flux.count();
        }
    }

    @Test
    void sauvegarderImage_fichierVide_doitEtreRefuse() throws Exception {
        MockMultipartFile vide = new MockMultipartFile("image", "a.png", "image/png", new byte[0]);

        assertThrows(IllegalArgumentException.class, () -> imageService.sauvegarderImage(vide, 5L));
        verifyNoInteractions(profanityClient, imageRepository);
        assertEquals(0, nombreDeFichiers());
    }

    @Test
    void sauvegarderImage_pasUneImage_doitEtreRefuse() throws Exception {
        MockMultipartFile script = new MockMultipartFile("image", "virus.sh", "application/x-sh", contenu);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> imageService.sauvegarderImage(script, 5L));
        assertEquals("Le fichier doit être une image.", ex.getMessage());
        verifyNoInteractions(profanityClient, imageRepository);
        assertEquals(0, nombreDeFichiers());
    }

    @Test
    void sauvegarderImage_refuseeParLaModeration_nEcritRienSurLeDisque() throws Exception {
        MockMultipartFile image = new MockMultipartFile("image", "photo.png", "image/png", contenu);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(new Idee()));
        when(profanityClient.verifierImage(any(byte[].class), eq("photo.png")))
                .thenReturn(new ImageResponse(false, "Image inappropriée"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> imageService.sauvegarderImage(image, 5L));

        assertEquals("Image inappropriée", ex.getMessage());
        verify(imageRepository, never()).save(any());
        assertEquals(0, nombreDeFichiers());
    }

    @Test
    void sauvegarderImage_moderationIndisponible_estRefuseeParPrudence() throws Exception {
        MockMultipartFile image = new MockMultipartFile("image", "photo.png", "image/png", contenu);
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(new Idee()));
        when(profanityClient.verifierImage(any(byte[].class), any())).thenReturn(new ImageResponse(null, null));

        assertThrows(RuntimeException.class, () -> imageService.sauvegarderImage(image, 5L));
        assertEquals(0, nombreDeFichiers());
    }

    @Test
    void sauvegarderImage_valide_doitRenommerLeFichierEtLeSauvegarder() throws Exception {
        MockMultipartFile image = new MockMultipartFile("image", "ma photo.png", "image/png", contenu);
        Idee idee = new Idee();
        when(ideeRepository.findById(5L)).thenReturn(Optional.of(idee));
        when(profanityClient.verifierImage(any(byte[].class), any())).thenReturn(new ImageResponse(true, "ok"));
        when(imageRepository.save(any(Image.class))).thenAnswer(inv -> inv.getArgument(0));

        Image res = imageService.sauvegarderImage(image, 5L);

        // nom généré (UUID) : le nom envoyé par le client n'est pas réutilisé
        assertNotEquals("ma photo.png", res.getCheminFichier());
        assertTrue(res.getCheminFichier().matches("[0-9a-f\\-]{36}\\.png"));
        assertSame(idee, res.getIdee());
        assertArrayEquals(contenu, Files.readAllBytes(dossierUpload.resolve(res.getCheminFichier())));
    }

    @Test
    void recupererFichierParNom_nomVide_doitEtreRefuse() {
        assertThrows(IllegalArgumentException.class, () -> imageService.recupererFichierParNom(null));
        assertThrows(IllegalArgumentException.class, () -> imageService.recupererFichierParNom(" "));
    }

    @Test
    void recupererFichierParNom_fichierAbsent_doitEtreRefuse() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> imageService.recupererFichierParNom("inexistant.png"));
        assertEquals("Fichier image introuvable.", ex.getMessage());
    }

    @Test
    void recupererFichierParNom_fichierExistant_doitRenvoyerSesOctets() throws Exception {
        Files.write(dossierUpload.resolve("abc.png"), contenu);

        assertArrayEquals(contenu, imageService.recupererFichierParNom("abc.png"));
    }
}
