package com.ecam.clickup.client;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class ProfanityClient {

    private final RestClient restClient;

    public ProfanityClient(@Value("${llm.url}") String url) {
        this.restClient = RestClient.create(url);
    }

    public void verifierTexte(String texte) {
        restClient.post()
                .uri("/analyse")
                .body(Map.of("texte", texte))
                .retrieve()
                .toBodilessEntity();
    }
}