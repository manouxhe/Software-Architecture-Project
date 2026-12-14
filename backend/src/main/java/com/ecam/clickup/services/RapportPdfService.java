package com.ecam.clickup.services;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.IdeeValidee;
import com.ecam.clickup.repositories.IdeeRepository;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

@Service
public class RapportPdfService {

    private static final Locale LOCALE_BE = Locale.forLanguageTag("fr-BE");
    private static final DateTimeFormatter FORMAT_DATE_HEURE = DateTimeFormatter.ofPattern("dd MMMM yyyy 'à' HH:mm",
            LOCALE_BE);
    private static final DateTimeFormatter FORMAT_MOIS = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE_BE);
    private static final DateTimeFormatter FORMAT_DATE_COURTE = DateTimeFormatter.ofPattern("dd/MM/yyyy", LOCALE_BE);

    private final IdeeRepository ideeRepository;
    private final ImageService imageService;

    public RapportPdfService(IdeeRepository ideeRepository, ImageService imageService) {
        this.ideeRepository = ideeRepository;
        this.imageService = imageService;
    }

    /**
     * Génère le rapport PDF complet en mémoire (sans rien écrire sur le disque).
     */
    public byte[] genererRapportTopIdees(List<IdeeValidee> ideesSelectionnees) {
        if (ideesSelectionnees == null || ideesSelectionnees.isEmpty()) {
            throw new IllegalArgumentException("Aucune idée à inclure dans le rapport PDF.");
        }

        List<Idee> toutesLesIdees = ideeRepository.findAllNotDeleted();
        String xhtml = construireXhtml(ideesSelectionnees, toutesLesIdees);

        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            builder.useFastMode();
            builder.withHtmlContent(xhtml, null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Erreur lors de la génération du rapport PDF : " + e.getMessage(), e);
        }
    }

    private String construireXhtml(List<IdeeValidee> selection, List<Idee> toutesLesIdees) {
        LocalDateTime maintenant = LocalDateTime.now();
        String moisTitre = capitaliser(maintenant.format(FORMAT_MOIS));
        String dateGeneration = maintenant.format(FORMAT_DATE_HEURE);

        int totalIdees = toutesLesIdees.size();
        long ideesPositives = toutesLesIdees.stream()
                .filter(i -> (i.getScoreUp() - i.getScoreDown()) > 0)
                .count();
        int totalVotes = toutesLesIdees.stream()
                .mapToInt(i -> i.getScoreUp() + i.getScoreDown())
                .sum();

        StringBuilder sb = new StringBuilder();
        sb.append("""
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE html PUBLIC "-//W3C//DTD XHTML 1.0 Strict//EN"
                  "http://www.w3.org/TR/xhtml1/DTD/xhtml1-strict.dtd">
                <html xmlns="http://www.w3.org/1999/xhtml" lang="fr">
                <head>
                  <meta charset="UTF-8" />
                  <style type="text/css">
                    @page {
                      size: A4;
                      margin: 16mm 14mm 18mm 14mm;
                      @bottom-left {
                        content: "ClickUp ECAM — Rapport automatique pour l'administration";
                        font-family: Helvetica, Arial, sans-serif;
                        font-size: 8pt;
                        color: #64748b;
                      }
                      @bottom-right {
                        content: "Page " counter(page) " / " counter(pages);
                        font-family: Helvetica, Arial, sans-serif;
                        font-size: 8pt;
                        color: #64748b;
                      }
                    }
                    body {
                      font-family: Helvetica, Arial, sans-serif;
                      font-size: 10pt;
                      color: #0f172a;
                      line-height: 1.45;
                      margin: 0;
                      padding: 0;
                    }
                    .header {
                      background-color: #253e84;
                      color: #ffffff;
                      padding: 18px 20px;
                      border-radius: 10px;
                      margin-bottom: 16px;
                    }
                    .header-kicker {
                      font-size: 8pt;
                      text-transform: uppercase;
                      letter-spacing: 1.2px;
                      color: #cbd5e1;
                      margin-bottom: 4px;
                    }
                    .header-title {
                      font-size: 18pt;
                      font-weight: bold;
                      margin: 0 0 6px 0;
                    }
                    .header-sub {
                      font-size: 9pt;
                      color: #e2e8f0;
                      margin: 0;
                    }
                    .section-title {
                      font-size: 12pt;
                      font-weight: bold;
                      color: #253e84;
                      border-bottom: 2px solid #e2e8f0;
                      padding-bottom: 4px;
                      margin: 18px 0 10px 0;
                    }
                    table.kpi-table {
                      width: 100%;
                      border-collapse: separate;
                      border-spacing: 8px 0;
                      margin: 0 -8px 14px -8px;
                    }
                    td.kpi-card {
                      width: 25%;
                      background-color: #f8fafc;
                      border: 1px solid #cbd5e1;
                      border-radius: 8px;
                      padding: 10px 8px;
                      text-align: center;
                      vertical-align: top;
                    }
                    .kpi-value {
                      font-size: 17pt;
                      font-weight: bold;
                      color: #253e84;
                      margin-bottom: 3px;
                    }
                    .kpi-value-green {
                      color: #059669;
                    }
                    .kpi-label {
                      font-size: 8pt;
                      color: #475569;
                    }
                    .chart-box {
                      background-color: #ffffff;
                      border: 1px solid #e2e8f0;
                      border-radius: 8px;
                      padding: 12px 14px;
                      margin-bottom: 12px;
                      page-break-inside: avoid;
                    }
                    .chart-title {
                      font-size: 10pt;
                      font-weight: bold;
                      color: #1e293b;
                      margin: 0 0 8px 0;
                    }
                    table.bar-table {
                      width: 100%;
                      border-collapse: collapse;
                    }
                    table.bar-table td {
                      padding: 4px 0;
                      vertical-align: middle;
                    }
                    .bar-label {
                      width: 34%;
                      font-size: 8.5pt;
                      color: #334155;
                      padding-right: 10px;
                    }
                    .bar-track-cell {
                      width: 50%;
                      padding-right: 10px;
                    }
                    .bar-track {
                      width: 100%;
                      background-color: #e2e8f0;
                      height: 11px;
                      border-radius: 5px;
                      overflow: hidden;
                    }
                    .bar-fill-blue {
                      background-color: #253e84;
                      height: 11px;
                    }
                    .bar-fill-green {
                      background-color: #10b981;
                      height: 11px;
                    }
                    .bar-fill-red {
                      background-color: #ef4444;
                      height: 11px;
                    }
                    .bar-fill-indigo {
                      background-color: #4f46e5;
                      height: 11px;
                    }
                    .bar-value {
                      width: 16%;
                      text-align: right;
                      font-size: 8.5pt;
                      font-weight: bold;
                      color: #1e293b;
                      white-space: nowrap;
                    }
                    table.two-col {
                      width: 100%;
                      border-collapse: separate;
                      border-spacing: 10px 0;
                      margin: 0 -10px;
                    }
                    table.two-col td.col {
                      width: 50%;
                      vertical-align: top;
                    }
                    .idea-card {
                      border: 1px solid #cbd5e1;
                      border-left: 5px solid #253e84;
                      border-radius: 8px;
                      padding: 13px 15px;
                      margin-bottom: 14px;
                      background-color: #ffffff;
                      page-break-inside: avoid;
                    }
                    table.idea-header {
                      width: 100%;
                      border-collapse: collapse;
                      margin-bottom: 6px;
                    }
                    .rank-badge {
                      display: inline-block;
                      background-color: #253e84;
                      color: #ffffff;
                      font-size: 8.5pt;
                      font-weight: bold;
                      padding: 2px 8px;
                      border-radius: 4px;
                      margin-right: 6px;
                    }
                    .idea-title {
                      font-size: 11.5pt;
                      font-weight: bold;
                      color: #0f172a;
                    }
                    .score-pill {
                      display: inline-block;
                      background-color: #ecfdf5;
                      color: #047857;
                      border: 1px solid #a7f3d0;
                      font-size: 8.5pt;
                      font-weight: bold;
                      padding: 3px 8px;
                      border-radius: 10px;
                      white-space: nowrap;
                    }
                    .meta-line {
                      font-size: 8.5pt;
                      color: #475569;
                      margin-bottom: 8px;
                    }
                    .meta-tag {
                      display: inline-block;
                      background-color: #eef2ff;
                      color: #253e84;
                      font-weight: bold;
                      padding: 1px 6px;
                      border-radius: 4px;
                      margin-right: 5px;
                    }
                    .idea-desc {
                      font-size: 9.5pt;
                      color: #334155;
                      margin: 6px 0 8px 0;
                    }
                    .idea-img-box {
                      margin-top: 8px;
                      text-align: center;
                      background-color: #f8fafc;
                      border: 1px solid #e2e8f0;
                      border-radius: 6px;
                      padding: 6px;
                    }
                    .idea-img {
                      max-width: 100%;
                      max-height: 210px;
                    }
                    .legend {
                      font-size: 8pt;
                      color: #64748b;
                      margin-top: 6px;
                    }
                    .dot {
                      display: inline-block;
                      width: 8px;
                      height: 8px;
                      border-radius: 4px;
                      margin-right: 4px;
                    }
                    .footer-note {
                      margin-top: 14px;
                      padding: 10px 12px;
                      background-color: #eef2ff;
                      border: 1px solid #c7d2fe;
                      border-radius: 8px;
                      font-size: 8.5pt;
                      color: #1e3a8a;
                    }
                  </style>
                </head>
                <body>
                """);

        // 1. En-tête
        sb.append("<div class=\"header\">")
                .append("<div class=\"header-kicker\">ClickUp ECAM — Boîte à idées étudiante</div>")
                .append("<div class=\"header-title\">Rapport mensuel des idées sélectionnées — ")
                .append(escapeHtml(moisTitre)).append("</div>")
                .append("<p class=\"header-sub\">Généré automatiquement le ")
                .append(escapeHtml(dateGeneration))
                .append(" • ").append(selection.size())
                .append(selection.size() > 1 ? " propositions transmises en attente de validation"
                        : " proposition transmise en attente de validation")
                .append("</p>")
                .append("</div>");

        // KPIs
        sb.append("<table class=\"kpi-table\"><tr>")
                .append(construireKpiCell(String.valueOf(selection.size()), "Idées transmises (Top 3)", true))
                .append(construireKpiCell(String.valueOf(totalIdees), "Total idées dans l'urne", false))
                .append(construireKpiCell(String.valueOf(ideesPositives), "Idées à score positif", false))
                .append(construireKpiCell(String.valueOf(totalVotes), "Votes cumulés", false))
                .append("</tr></table>");

        // Graphique comparatif du Top sélectionné (Pour / Contre / Score net)
        sb.append("<div class=\"section-title\">1. Comparatif des scores du Top sélectionné</div>");
        sb.append(construireGraphiqueTop(selection));

        // Graphiques de répartition globale (Catégories + Promos)
        sb.append("<div class=\"section-title\">2. Vue d'ensemble de l'urne</div>");
        sb.append(construireGraphiquesRepartition(toutesLesIdees));

        // Fiches détaillées des idées sélectionnées
        sb.append("<div class=\"section-title\">3. Détail des idées transmises à l'administration</div>");
        int rang = 1;
        for (IdeeValidee iv : selection) {
            sb.append(construireFicheIdee(iv, rang++));
        }

        // Encadré action
        sb.append("<div class=\"footer-note\">")
                .append("<strong>Prochaine étape :</strong> ces propositions sont désormais visibles en grisé dans l'onglet ")
                .append("<strong>Idées validées</strong> (accès administrateur). Vous pouvez les valider pour les publier aux étudiants, les modifier ou les supprimer.")
                .append("</div>");

        sb.append("</body></html>");
        return sb.toString();
    }

    private String construireKpiCell(String valeur, String libelle, boolean vert) {
        return "<td class=\"kpi-card\">"
                + "<div class=\"kpi-value" + (vert ? " kpi-value-green" : "") + "\">"
                + escapeHtml(valeur) + "</div>"
                + "<div class=\"kpi-label\">" + escapeHtml(libelle) + "</div>"
                + "</td>";
    }

    private String construireGraphiqueTop(List<IdeeValidee> selection) {
        int maxVotes = selection.stream()
                .mapToInt(iv -> {
                    Idee src = iv.getIdee();
                    if (src != null) {
                        return Math.max(src.getScoreUp(),
                                Math.max(src.getScoreDown(), Math.max(1, src.getScoreUp() - src.getScoreDown())));
                    }
                    return Math.max(1, iv.getScoreFinal() != null ? iv.getScoreFinal() : 1);
                })
                .max()
                .orElse(1);

        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"chart-box\">")
                .append("<div class=\"chart-title\">Votes Pour, Contre et Score net par idée retenue</div>")
                .append("<table class=\"bar-table\">");

        int rang = 1;
        for (IdeeValidee iv : selection) {
            Idee src = iv.getIdee();
            int scoreUp = src != null ? src.getScoreUp()
                    : Math.max(0, iv.getScoreFinal() != null ? iv.getScoreFinal() : 0);
            int scoreDown = src != null ? src.getScoreDown() : 0;
            int scoreNet = iv.getScoreFinal() != null ? iv.getScoreFinal() : (scoreUp - scoreDown);

            int pctUp = Math.max(4, Math.round((scoreUp * 100f) / maxVotes));
            int pctDown = scoreDown > 0 ? Math.max(4, Math.round((scoreDown * 100f) / maxVotes)) : 0;

            String titreCourt = tronquer(iv.getTitre(), 38);

            sb.append("<tr>")
                    .append("<td class=\"bar-label\"><strong>#").append(rang++).append("</strong> ")
                    .append(escapeHtml(titreCourt)).append("</td>")
                    .append("<td class=\"bar-track-cell\">")
                    .append("<div class=\"bar-track\" style=\"margin-bottom:3px;\">")
                    .append("<div class=\"bar-fill-green\" style=\"width:").append(pctUp).append("%;\"></div>")
                    .append("</div>")
                    .append("<div class=\"bar-track\">")
                    .append("<div class=\"bar-fill-red\" style=\"width:").append(pctDown).append("%;\"></div>")
                    .append("</div>")
                    .append("</td>")
                    .append("<td class=\"bar-value\">")
                    .append("+").append(scoreNet)
                    .append(" <span style=\"font-weight:normal;color:#64748b;font-size:7.5pt;\">(")
                    .append(scoreUp).append(" / ").append(scoreDown).append(")</span>")
                    .append("</td>")
                    .append("</tr>");
        }

        sb.append("</table>")
                .append("<div class=\"legend\">")
                .append("<span class=\"dot\" style=\"background-color:#10b981;\"></span>Votes Pour &nbsp;&nbsp;")
                .append("<span class=\"dot\" style=\"background-color:#ef4444;\"></span>Votes Contre &nbsp;&nbsp;")
                .append("• Colonne droite : Score net (Pour / Contre)")
                .append("</div>")
                .append("</div>");

        return sb.toString();
    }

    private String construireGraphiquesRepartition(List<Idee> toutesLesIdees) {
        Map<String, Long> parCategorie = compterEtTrier(
                toutesLesIdees.stream()
                        .map(i -> (i.getCategorie() == null || i.getCategorie().isBlank()) ? "Sans catégorie"
                                : i.getCategorie())
                        .toList());
        Map<String, Long> parAnnee = compterEtTrier(
                toutesLesIdees.stream()
                        .map(i -> (i.getAnneeConcernee() == null || i.getAnneeConcernee().isBlank()) ? "Tous"
                                : i.getAnneeConcernee())
                        .toList());

        return "<table class=\"two-col\"><tr>"
                + "<td class=\"col\">"
                + construireMiniHistogramme("Répartition par catégorie", parCategorie, "bar-fill-blue") + "</td>"
                + "<td class=\"col\">"
                + construireMiniHistogramme("Répartition par public visé", parAnnee, "bar-fill-indigo") + "</td>"
                + "</tr></table>";
    }

    private String construireMiniHistogramme(String titre, Map<String, Long> donnees, String classeCouleur) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"chart-box\">")
                .append("<div class=\"chart-title\">").append(escapeHtml(titre)).append("</div>");

        if (donnees.isEmpty()) {
            sb.append("<div style=\"font-size:8.5pt;color:#64748b;\">Aucune donnée disponible.</div>");
        } else {
            long max = donnees.values().stream().mapToLong(Long::longValue).max().orElse(1L);
            long total = donnees.values().stream().mapToLong(Long::longValue).sum();

            sb.append("<table class=\"bar-table\">");
            int limite = 0;
            for (Map.Entry<String, Long> entry : donnees.entrySet()) {
                if (limite++ >= 6)
                    break;
                int pctLargeur = Math.max(6, Math.round((entry.getValue() * 100f) / max));
                int pctPart = Math.round((entry.getValue() * 100f) / Math.max(1L, total));

                sb.append("<tr>")
                        .append("<td class=\"bar-label\" style=\"width:42%;\">")
                        .append(escapeHtml(tronquer(entry.getKey(), 22))).append("</td>")
                        .append("<td class=\"bar-track-cell\" style=\"width:38%;\">")
                        .append("<div class=\"bar-track\"><div class=\"").append(classeCouleur)
                        .append("\" style=\"width:").append(pctLargeur).append("%;\"></div></div>")
                        .append("</td>")
                        .append("<td class=\"bar-value\" style=\"width:20%;\">")
                        .append(entry.getValue()).append(" (").append(pctPart).append("%)")
                        .append("</td>")
                        .append("</tr>");
            }
            sb.append("</table>");
        }

        sb.append("</div>");
        return sb.toString();
    }

    private String construireFicheIdee(IdeeValidee iv, int rang) {
        Idee src = iv.getIdee();
        String categorie = (src != null && src.getCategorie() != null && !src.getCategorie().isBlank())
                ? src.getCategorie()
                : "Général";
        String annee = (src != null && src.getAnneeConcernee() != null && !src.getAnneeConcernee().isBlank())
                ? src.getAnneeConcernee()
                : "Tous";
        String dateCreation = (src != null && src.getDateCreation() != null)
                ? src.getDateCreation().format(FORMAT_DATE_COURTE)
                : "—";
        String auteur = (src != null && src.getAuteur() != null)
                ? (src.getAuteur().getPseudo() != null ? src.getAuteur().getPseudo() : src.getAuteur().getEmail())
                : "Administration";

        int scoreNet = iv.getScoreFinal() != null
                ? iv.getScoreFinal()
                : (src != null ? src.getScoreUp() - src.getScoreDown() : 0);

        StringBuilder sb = new StringBuilder();
        sb.append("<div class=\"idea-card\">");

        // Ligne titre + score
        sb.append("<table class=\"idea-header\"><tr>")
                .append("<td style=\"vertical-align:middle;\">")
                .append("<span class=\"rank-badge\">#").append(rang).append("</span>")
                .append("<span class=\"idea-title\">").append(escapeHtml(iv.getTitre())).append("</span>")
                .append("</td>")
                .append("<td style=\"text-align:right;vertical-align:middle;\">")
                .append("<span class=\"score-pill\">Score : +").append(scoreNet).append("</span>")
                .append("</td>")
                .append("</tr></table>");

        // Métadonnées
        sb.append("<div class=\"meta-line\">")
                .append("<span class=\"meta-tag\">").append(escapeHtml(annee)).append("</span>")
                .append("<span class=\"meta-tag\">").append(escapeHtml(categorie)).append("</span>")
                .append("Proposée par <strong>").append(escapeHtml(auteur)).append("</strong>")
                .append(" • le ").append(escapeHtml(dateCreation));

        if (src != null) {
            sb.append(" • ").append(src.getScoreUp()).append(" Pour / ")
                    .append(src.getScoreDown()).append(" Contre");
        }
        sb.append("</div>");

        // Description complète (conserve les retours à la ligne)
        String descHtml = escapeHtml(iv.getDescription()).replace("\n", "<br />");
        sb.append("<div class=\"idea-desc\">").append(descHtml).append("</div>");

        // Image intégrée (PNG / JPG uniquement pour la compatibilité PDFBox)
        String dataUri = chargerImageEnBase64(iv.getCheminImage());
        if (dataUri != null) {
            sb.append("<div class=\"idea-img-box\">")
                    .append("<img class=\"idea-img\" src=\"").append(dataUri).append("\" alt=\"Illustration\" />")
                    .append("</div>");
        }

        sb.append("</div>");
        return sb.toString();
    }

    private String chargerImageEnBase64(String cheminImage) {
        if (cheminImage == null || cheminImage.isBlank()) {
            return null;
        }
        String lower = cheminImage.toLowerCase(Locale.ROOT);
        String mime;
        if (lower.endsWith(".png")) {
            mime = "image/png";
        } else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            mime = "image/jpeg";
        } else {
            // PDFBox ne décode pas le WebP nativement sans plugin supplémentaire : on
            // ignore proprement
            return null;
        }

        try {
            byte[] bytes = imageService.recupererFichierParNom(cheminImage);
            return "data:" + mime + ";base64," + Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            System.err.println("Impossible d'intégrer l'image " + cheminImage + " dans le PDF : " + e.getMessage());
            return null;
        }
    }

    private Map<String, Long> compterEtTrier(List<String> valeurs) {
        Map<String, Long> brut = valeurs.stream()
                .collect(Collectors.groupingBy(v -> v, Collectors.counting()));

        return brut.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new));
    }

    private String tronquer(String texte, int max) {
        if (texte == null)
            return "";
        if (texte.length() <= max)
            return texte;
        return texte.substring(0, max - 3) + "...";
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