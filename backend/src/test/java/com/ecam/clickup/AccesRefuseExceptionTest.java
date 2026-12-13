package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import com.ecam.clickup.exceptions.AccesRefuseException;

public class AccesRefuseExceptionTest {

    @Test
    void constructeur_doitConserverLeMessageEtEtreUnRuntimeException() {
        AccesRefuseException ex = new AccesRefuseException("Réservé aux admins");

        assertEquals("Réservé aux admins", ex.getMessage());
        assertInstanceOf(RuntimeException.class, ex);
    }
}