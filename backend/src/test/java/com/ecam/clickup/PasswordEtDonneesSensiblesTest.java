package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Field;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ecam.clickup.config.PasswordConfig;
import com.ecam.clickup.models.Idee;
import com.ecam.clickup.models.Utilisateur;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Sécurité : hachage des mots de passe (BCrypt) et données sensibles
 * qui ne doivent jamais sortir dans les réponses JSON.
 */
public class PasswordEtDonneesSensiblesTest {

    private final PasswordEncoder encoder = new PasswordConfig().passwordEncoder();

    @Test
    void passwordEncoder_doitEtreBCrypt() {
        assertInstanceOf(BCryptPasswordEncoder.class, encoder);
    }

    @Test
    void hash_neDoitPasContenirLeMotDePasseEnClair() {
        String hash = encoder.encode("manar123");

        assertNotEquals("manar123", hash);
        assertFalse(hash.contains("manar123"));
        assertTrue(hash.startsWith("$2a$") || hash.startsWith("$2b$") || hash.startsWith("$2y$"));
    }

    @Test
    void hash_doitEtreSale_deuxEncodagesDifferents() {
        // le sel aléatoire empêche de reconnaître deux mots de passe identiques
        assertNotEquals(encoder.encode("secret"), encoder.encode("secret"));
    }

    @Test
    void matches_doitAccepterLeBonMotDePasseEtRefuserLesAutres() {
        String hash = encoder.encode("secret");

        assertTrue(encoder.matches("secret", hash));
        assertFalse(encoder.matches("Secret", hash));
        assertFalse(encoder.matches("", hash));
    }

    @Test
    void motDePasse_doitEtreEnEcritureSeule_dansLeJson() throws Exception {
        Field champ = Utilisateur.class.getDeclaredField("motDePasse");
        JsonProperty annotation = champ.getAnnotation(JsonProperty.class);

        assertNotNull(annotation, "motDePasse doit être annoté @JsonProperty");
        assertEquals(JsonProperty.Access.WRITE_ONLY, annotation.access());
    }

    @Test
    void auteurDUneIdee_nEstJamaisSerialise() throws Exception {
        // évite d'exposer l'e-mail (et le reste du compte) de l'auteur dans le feed
        Field champ = Idee.class.getDeclaredField("auteur");

        assertNotNull(champ.getAnnotation(JsonIgnore.class));
    }
}
