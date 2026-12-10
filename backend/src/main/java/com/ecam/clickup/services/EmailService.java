package com.ecam.clickup.services;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.ecam.clickup.models.IdeeValidee;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailService {

    private static final Locale LOCALE_BE = Locale.forLanguageTag("fr-BE");
    private static final DateTimeFormatter FORMAT_MOIS = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE_BE);
    private static final DateTimeFormatter FORMAT_FICHIER = DateTimeFormatter.ofPattern("yyyy-MM");

    private final JavaMailSender mailSender;
    private final String expediteur;
    private final String destinataire;
    private final String frontendUrl;

    public EmailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String expediteur,
            @Value("${app.report.recipient}") String destinataire,
            @Value("${app.frontend.url}") String frontendUrl) {
        this.mailSender = mailSender;
        this.expediteur = expediteur;
        this.destinataire = destinataire;
        this.frontendUrl = frontendUrl;
    }

    public void envoyerRapportMensuel(List<IdeeValidee> ideesSelectionnees, byte[] pdfBytes) {
        if (ideesSelectionnees == null || ideesSelectionnees.isEmpty()) {
            return; // Sécurité : jamais d'email s'il y a 0 idée
        }

        LocalDateTime maintenant = LocalDateTime.now();
        String mois = capitaliser(maintenant.format(FORMAT_MOIS));
        String nomFichier = "rapport-idees-ecam-" + maintenant.format(FORMAT_FICHIER) + ".pdf";
        String lienValidation = frontendUrl.replaceAll("/+$", "") + "/idees-validees";

        String sujet = "[ClickUp ECAM] Rapport mensuel — "
                + ideesSelectionnees.size()
                + (ideesSelectionnees.size() > 1 ? " idées sélectionnées" : " idée sélectionnée")
                + " (" + mois + ")";

        String texteBrut = construireTexteBrut(ideesSelectionnees, mois, lienValidation);
        String html = construireHtml(ideesSelectionnees, mois, lienValidation);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(expediteur);
            helper.setTo(destinataire);
            helper.setSubject(sujet);
            helper.setText(texteBrut, html);
            helper.addAttachment(nomFichier, new ByteArrayResource(pdfBytes), "application/pdf");

            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Impossible de préparer l'email du rapport : " + e.getMessage(), e);
        }
    }

    private String construireTexteBrut(List<IdeeValidee> idees, String mois, String lienValidation) {
        StringBuilder sb = new StringBuilder();
        sb.append("Bonjour,\n\n")
                .append("La sélection mensuelle ClickUp ECAM (").append(mois).append(") vient d'être effectuée.\n")
                .append(idees.size())
                .append(idees.size() > 1
                        ? " idées ayant obtenu les meilleurs scores positifs ont été transférées en attente de validation :\n\n"
                        : " idée ayant obtenu un score positif a été transférée en attente de validation :\n\n");

        int rang = 1;
        for (IdeeValidee iv : idees) {
            int score = iv.getScoreFinal() != null ? iv.getScoreFinal() : 0;
            sb.append(rang++).append(". ").append(iv.getTitre())
                    .append(" (Score : +").append(score).append(")\n");
        }

        sb.append(
                "\nVous trouverez en pièce jointe le rapport PDF complet avec les statistiques, graphiques et détails de chaque proposition.\n\n")
                .append("Accéder à l'espace de validation : ").append(lienValidation).append("\n\n")
                .append("Cordialement,\nClickUp ECAM");
        return sb.toString();
    }

    private String construireHtml(List<IdeeValidee> idees, String mois, String lienValidation) {
        StringBuilder items = new StringBuilder();
        int rang = 1;
        for (IdeeValidee iv : idees) {
            int score = iv.getScoreFinal() != null ? iv.getScoreFinal() : 0;
            items.append("<li style=\"margin-bottom:8px;\">")
                    .append("<strong>#").append(rang++).append(" — ")
                    .append(escapeHtml(iv.getTitre())).append("</strong> ")
                    .append("<span style=\"display:inline-block;background-color:#ecfdf5;color:#047857;")
                    .append("border:1px solid #a7f3d0;border-radius:10px;padding:1px 8px;font-size:12px;font-weight:bold;\">")
                    .append("+").append(score).append(" votes</span>")
                    .append("</li>");
        }

        String intro = idees.size() > 1
                ? idees.size()
                        + " propositions ayant obtenu les meilleurs scores positifs ont été transférées en attente de validation :"
                : "1 proposition ayant obtenu un score positif a été transférée en attente de validation :";

        return """
                <!DOCTYPE html>
                <html lang="fr">
                <body style="margin:0;padding:24px;background-color:#f8fafc;font-family:Helvetica,Arial,sans-serif;color:#0f172a;">
                  <div style="max-width:600px;margin:0 auto;background-color:#ffffff;border:1px solid #d5d7d8;border-radius:14px;overflow:hidden;">
                    <div style="background-color:#253e84;color:#ffffff;padding:20px 24px;">
                      <div style="font-size:11px;text-transform:uppercase;letter-spacing:1px;color:#cbd5e1;">ClickUp ECAM</div>
                      <h1 style="margin:6px 0 0 0;font-size:20px;">Rapport mensuel des idées — %s</h1>
                    </div>
                    <div style="padding:24px;font-size:14px;line-height:1.6;">
                      <p style="margin-top:0;">Bonjour,</p>
                      <p>%s</p>
                      <ul style="padding-left:20px;margin:14px 0;">%s</ul>
                      <p>
                        Vous trouverez en <strong>pièce jointe le rapport PDF complet</strong> incluant les statistiques de l'urne,
                        les graphiques comparatifs ainsi que le détail de chaque proposition.
                      </p>
                      <div style="margin:24px 0;text-align:center;">
                        <a href="%s" style="display:inline-block;background-color:#253e84;color:#ffffff;text-decoration:none;font-weight:bold;padding:12px 22px;border-radius:10px;">
                          Consulter et valider les idées
                        </a>
                      </div>
                      <p style="font-size:12px;color:#64748b;border-top:1px solid #e2e8f0;padding-top:14px;margin-bottom:0;">
                        Cet email a été envoyé automatiquement par la plateforme ClickUp ECAM.
                      </p>
                    </div>
                  </div>
                </body>
                </html>
                """
                .formatted(
                        escapeHtml(mois),
                        escapeHtml(intro),
                        items.toString(),
                        escapeHtml(lienValidation));
    }

    private String capitaliser(String texte) {
        if (texte == null || texte.isBlank())
            return "";
        return texte.substring(0, 1).toUpperCase(LOCALE_BE) + texte.substring(1);
    }

    private String escapeHtml(String texte) {
        if (texte == null)
            return "";
        return texte
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}