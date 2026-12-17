package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import com.ecam.clickup.controllers.AuthController;
import com.ecam.clickup.dto.LoginRequest;
import com.ecam.clickup.models.Utilisateur;
import com.ecam.clickup.services.UtilisateurService;

/**
 * Sécurité : connexion / déconnexion.
 * Le controller ne crée une session que si les identifiants sont corrects.
 */
@ExtendWith(MockitoExtension.class)
public class AuthControllerTest {

    @Mock
    private UtilisateurService utilisateurService;
    @InjectMocks
    private AuthController authController;

    @Test
    void login_identifiantsCorrects_doitCreerSessionAvecUserId() {
        Utilisateur user = new Utilisateur();
        user.setId(7L);
        when(utilisateurService.connecter("12345@ecam.be", "secret")).thenReturn(Optional.of(user));
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");

        ResponseEntity<Utilisateur> res = authController.login(new LoginRequest("12345@ecam.be", "secret"), request);

        assertEquals(200, res.getStatusCode().value());
        assertSame(user, res.getBody());
        assertEquals(7L, request.getSession(false).getAttribute("userId"));
    }

    @Test
    void login_identifiantsIncorrects_doitRenvoyer401SansSession() {
        when(utilisateurService.connecter("12345@ecam.be", "mauvais")).thenReturn(Optional.empty());
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");

        ResponseEntity<Utilisateur> res = authController.login(new LoginRequest("12345@ecam.be", "mauvais"), request);

        assertEquals(401, res.getStatusCode().value());
        assertNull(res.getBody());
        assertNull(request.getSession(false), "Aucune session ne doit être créée après un échec");
    }

    @Test
    void logout_doitInvaliderLaSessionEtExpirerLeCookie() {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", 7L);
        MockHttpServletResponse response = new MockHttpServletResponse();

        authController.logout(session, response);

        assertTrue(session.isInvalid());
        String cookie = response.getHeader(HttpHeaders.SET_COOKIE);
        assertNotNull(cookie);
        assertTrue(cookie.startsWith("token="));
        assertTrue(cookie.contains("Max-Age=0"));
        assertTrue(cookie.contains("HttpOnly"));
    }
}
