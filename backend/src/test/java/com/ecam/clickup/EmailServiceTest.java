package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import com.ecam.clickup.models.IdeeValidee;
import com.ecam.clickup.services.EmailService;

import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;

@ExtendWith(MockitoExtension.class)
public class EmailServiceTest {
    @Mock
    private JavaMailSender mailSender;
    @InjectMocks
    private EmailService emailService;

    @BeforeEach
    void setup() {
        ReflectionTestUtils.setField(emailService, "expediteur", "noreply@ecam.be");
        ReflectionTestUtils.setField(emailService, "destinataire", "admin@ecam.be");
        ReflectionTestUtils.setField(emailService, "frontendUrl", "http://localhost:3000/");
    }

    @Test
    void envoyerRapportMensuel_aucuneIdee_neDoitPasEnvoyerDeMail() {
        emailService.envoyerRapportMensuel(Collections.emptyList(), new byte[] { 1, 2, 3 });
        verifyNoInteractions(mailSender);
    }

    @Test
    void envoyerRapportMensuel_uneIdee_doitPreparerEtEnvoyerLeMailAvecPieceJointe() throws Exception {
        MimeMessage mimeMessage = new MimeMessage((Session) null);
        when(mailSender.createMimeMessage()).thenReturn(mimeMessage);

        IdeeValidee idee = new IdeeValidee();
        idee.setTitre("Installer des fontaines à eau");
        idee.setScoreFinal(18);

        byte[] fauxPdf = "%PDF contenu test".getBytes(); // contenu du faux mail

        emailService.envoyerRapportMensuel(List.of(idee), fauxPdf);
        // verification des détails d'envoi
        verify(mailSender, times(1)).send(mimeMessage);
        assertEquals("noreply@ecam.be", mimeMessage.getFrom()[0].toString());
        assertEquals("admin@ecam.be", mimeMessage.getAllRecipients()[0].toString());
        assertTrue(mimeMessage.getSubject().startsWith("[ClickUp ECAM] Rapport mensuel — 1 idée sélectionnée ("));
        // vérifications du contenu du mail
        assertInstanceOf(Multipart.class, mimeMessage.getContent());
        Multipart multipart = (Multipart) mimeMessage.getContent();
        assertEquals(2, multipart.getCount()); // texte du mail et piece jointe
        // verifications que la piece jointe est bien un pdf
        String nomPieceJointe = multipart.getBodyPart(1).getFileName();
        assertNotNull(nomPieceJointe);
        assertTrue(nomPieceJointe.startsWith("rapport-idees-ecam-"));
        assertTrue(nomPieceJointe.endsWith(".pdf"));
    }
}
