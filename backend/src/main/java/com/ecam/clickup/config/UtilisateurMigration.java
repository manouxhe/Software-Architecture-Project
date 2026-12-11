package com.ecam.clickup.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Applies backward-compatible SQLite changes to existing user records. */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class UtilisateurMigration implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurMigration(JdbcTemplate jdbcTemplate, PasswordEncoder passwordEncoder) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureColumn("pseudo", "varchar(255)");
        ensureColumn("annee_etudes", "varchar(255)");
        backfillMissingAndDuplicatePseudos();
        hashLegacyPasswords();
        jdbcTemplate.execute(
                "CREATE UNIQUE INDEX IF NOT EXISTS uk_utilisateur_pseudo ON utilisateur(pseudo)");
    }

    private void ensureColumn(String columnName, String columnType) {
        List<Map<String, Object>> columns = jdbcTemplate.queryForList("PRAGMA table_info(utilisateur)");
        boolean exists = columns.stream().anyMatch(column ->
                columnName.equalsIgnoreCase(String.valueOf(column.get("name"))));
        if (!exists) {
            jdbcTemplate.execute("ALTER TABLE utilisateur ADD COLUMN " + columnName + " " + columnType);
        }
    }

    private void backfillMissingAndDuplicatePseudos() {
        List<Map<String, Object>> users = jdbcTemplate.queryForList(
                "SELECT id, pseudo FROM utilisateur ORDER BY id");
        Set<String> usedPseudos = new HashSet<>();

        for (Map<String, Object> user : users) {
            long id = ((Number) user.get("id")).longValue();
            Object value = user.get("pseudo");
            String pseudo = value == null ? null : value.toString().trim();

            if (pseudo != null && !pseudo.isEmpty()
                    && usedPseudos.add(pseudo.toLowerCase(Locale.ROOT))) {
                continue;
            }

            String replacement = "UTILISATEUR_" + id;
            int suffix = 1;
            while (!usedPseudos.add(replacement.toLowerCase(Locale.ROOT))) {
                replacement = "UTILISATEUR_" + id + "_" + suffix++;
            }
            jdbcTemplate.update("UPDATE utilisateur SET pseudo = ? WHERE id = ?", replacement, id);
        }
    }

    private void hashLegacyPasswords() {
        List<Map<String, Object>> users = jdbcTemplate.queryForList(
                "SELECT id, mot_de_passe FROM utilisateur WHERE mot_de_passe IS NOT NULL");

        for (Map<String, Object> user : users) {
            long id = ((Number) user.get("id")).longValue();
            String password = user.get("mot_de_passe").toString();
            if (!isBcryptHash(password)) {
                jdbcTemplate.update("UPDATE utilisateur SET mot_de_passe = ? WHERE id = ?",
                        passwordEncoder.encode(password), id);
            }
        }
    }

    private boolean isBcryptHash(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }
}
