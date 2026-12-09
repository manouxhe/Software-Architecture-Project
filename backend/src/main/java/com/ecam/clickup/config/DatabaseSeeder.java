package com.ecam.clickup.config;

import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.repositories.UtilisateurRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DatabaseSeeder {

    @Bean
    public CommandLineRunner initDatabase(UtilisateurRepository utilisateurRepo,
                                          PasswordEncoder encoder) {
        return args -> {
            // Ne s'exécute que si la table est complètement vide
            if (utilisateurRepo.count() == 0) {
                System.out.println("🌱 Initialisation des données de test...");

                Utilisateur manar = new Utilisateur();
                manar.setEmail("23346@ecam.be");
                manar.setMotDePasse(encoder.encode("manar123"));
                manar.setRole("ELEVE");
                manar.setPseudo("MAN");

                Utilisateur charlotte = new Utilisateur();
                charlotte.setEmail("25458@ecam.be");
                charlotte.setMotDePasse(encoder.encode("charlotte123"));
                charlotte.setRole("ELEVE");
                charlotte.setPseudo("CHA");

                Utilisateur kenza = new Utilisateur();
                kenza.setEmail("23268@ecam.be");
                kenza.setMotDePasse(encoder.encode("kenza123"));
                kenza.setRole("ELEVE");
                kenza.setPseudo("KZ");

                Utilisateur nomena = new Utilisateur();
                nomena.setEmail("22336@ecam.be");
                nomena.setMotDePasse(encoder.encode("nomena123"));
                nomena.setRole("ELEVE");
                nomena.setPseudo("NM");

                Utilisateur ayoub = new Utilisateur();
                ayoub.setEmail("23218@ecam.be");
                ayoub.setMotDePasse(encoder.encode("ayoub123"));
                ayoub.setRole("ELEVE");
                ayoub.setPseudo("AY");

                Utilisateur admin = new Utilisateur();
                admin.setEmail("27000@ecam.be");
                admin.setMotDePasse(encoder.encode("admin123"));
                admin.setRole("ADMIN");
                admin.setPseudo("ADMIN_CLICKUP");


                // Sauvegarde de tous les utilisateurs
                utilisateurRepo.save(manar);
                utilisateurRepo.save(charlotte);
                utilisateurRepo.save(kenza);
                utilisateurRepo.save(nomena);
                utilisateurRepo.save(ayoub);
                utilisateurRepo.save(admin);

                System.out.println("Users added successfully");
            } else {
                System.out.println("Database already set");
            }
        };
    }
}