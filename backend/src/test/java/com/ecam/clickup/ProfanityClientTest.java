package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;

import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.ecam.clickup.client.ProfanityClient;
import com.ecam.clickup.client.ProfanityClient.AnalyseResponse;
import com.ecam.clickup.client.ProfanityClient.ImageResponse;
import com.sun.net.httpserver.HttpServer;

public class ProfanityClientTest {

    private HttpServer fauxServeur;
    private ProfanityClient profanityClient;

    @BeforeEach
    void setUp() throws Exception {
        // Démarre un mini serveur HTTP local sur un port disponible automatiquement
        // pour avoir une URL
        fauxServeur = HttpServer.create(new InetSocketAddress(0), 0);
        fauxServeur.start();

        int port = fauxServeur.getAddress().getPort();
        profanityClient = new ProfanityClient("http://localhost:" + port);
    }

    @AfterEach
    void tearDown() {
        fauxServeur.stop(0);
    }

    private void simulerRoute(String chemin, int status, String jsonReponse) {
        fauxServeur.createContext(chemin, exchange -> {
            byte[] bytes = jsonReponse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        });
    }

    @Test
    void verifierTexte_reponseValide_doitRetournerAnalyse() {
        simulerRoute("/analyse", 200, """
                {
                  "est_une_idee": true,
                  "cours": "Informatique",
                  "filiere": "4MIN",
                  "annee": "MA1",
                  "propose_nouveau_cours": false,
                  "raison": null
                }
                """);

        AnalyseResponse res = profanityClient.verifierTexte("Avoir plus d heures de cours");

        assertTrue(res.est_une_idee());
        assertEquals("MA1", res.annee());
        assertEquals("4MIN", res.filiere());
    }

    @Test
    void verifierTexte_erreur400_doitRetournerRefus() {
        simulerRoute("/analyse", 400, "{\"error\": \"Bad request\"}");

        AnalyseResponse res = profanityClient.verifierTexte("Texte interdit");
        // on vérifie l'assimilation entre l'erreur 400 et est_une_idée et raison
        assertFalse(res.est_une_idee());
        assertEquals("Le texte contient des termes inappropriés ou est vide.", res.raison());
    }

    @Test
    void verifierImage_erreur400_doitRetournerImageRejetee() {
        simulerRoute("/analyse-image", 400, "{\"error\": \"Invalid image\"}");

        ImageResponse res = profanityClient.verifierImage(new byte[] { 1, 2, 3 }, null);

        assertFalse(res.est_decente());
        assertEquals("Image invalide ou rejetée.", res.raison());
    }

}
