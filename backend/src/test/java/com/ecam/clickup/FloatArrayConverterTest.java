package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.ecam.clickup.models.FloatArrayConverter;

/** Stockage des embeddings en TEXT dans SQLite : l'aller-retour ne doit rien perdre. */
public class FloatArrayConverterTest {

    private final FloatArrayConverter converter = new FloatArrayConverter();

    @Test
    void allerRetour_doitConserverLeVecteur() {
        float[] vecteur = { 0.12f, -0.03f, 1.0f, -1.0f, 0f };

        String texte = converter.convertToDatabaseColumn(vecteur);
        float[] relu = converter.convertToEntityAttribute(texte);

        assertEquals("[0.12, -0.03, 1.0, -1.0, 0.0]", texte);
        assertArrayEquals(vecteur, relu);
    }

    @Test
    void null_doitResterNull() {
        assertNull(converter.convertToDatabaseColumn(null));
        assertNull(converter.convertToEntityAttribute(null));
        assertNull(converter.convertToEntityAttribute("  "));
    }

    @Test
    void notationScientifique_doitEtreRelue() {
        float[] petit = { 1.0E-5f };

        assertArrayEquals(petit, converter.convertToEntityAttribute(converter.convertToDatabaseColumn(petit)));
    }
}
