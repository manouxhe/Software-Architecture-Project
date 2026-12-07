package com.ecam.clickup.client;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ProfanityClient {

    private final RestClient restClient;

    public ProfanityClient(@Value("${llm.url}") String url) {
        this.restClient = RestClient.create(url);
    }

    // Route 1 : Page création d'idée
    public AnalyseResponse verifierTexte(String texte) {
        try {
            AnalyseResponse reponse = restClient.post()
                    .uri("/analyse")
                    .body(Map.of("texte", texte))
                    .retrieve()
                    .body(AnalyseResponse.class);

            if (reponse == null) {
                throw new RestClientException("Réponse vide du service LLM");
            }
            return reponse;
        } catch (HttpClientErrorException e) {
            // Quand server.ts renvoie 400 (insulte détectée par ProfanityChecker ou texte
            // vide)
            return new AnalyseResponse(
                    false,
                    null,
                    null,
                    null,
                    false,
                    "Le texte contient des termes inappropriés ou est vide.");
        }
    }

    // Route 2 : Page Feed (image seule vers /analyse-image)
    public ImageResponse verifierImage(byte[] imageBytes, String nomFichier) {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

        ByteArrayResource resource = new ByteArrayResource(imageBytes) {
            @Override
            public String getFilename() {
                return (nomFichier != null && !nomFichier.isBlank()) ? nomFichier : "image.jpg";
            }
        };
        body.add("image", resource);

        try {
            ImageResponse reponse = restClient.post()
                    .uri("/analyse-image")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(ImageResponse.class);

            if (reponse == null) {
                throw new RestClientException("Réponse vide du service LLM pour l'image");
            }
            return reponse;
        } catch (HttpClientErrorException e) {
            // Quand server.ts renvoie 400 (aucune image fournie ou format invalide)
            return new ImageResponse(false, "Image invalide ou rejetée.");
        }
    }

    public record AnalyseResponse(
            Boolean est_une_idee,
            String cours,
            String filiere,
            String annee,
            Boolean propose_nouveau_cours,
            String raison) {
    }

    // Réponse JSON de /analyse-image (image seule)
    public record ImageResponse(
            Boolean est_decente,
            String raison) {
    }
}