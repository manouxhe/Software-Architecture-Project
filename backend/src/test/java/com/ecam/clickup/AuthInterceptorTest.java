package com.ecam.clickup;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.util.ReflectionTestUtils;

import com.ecam.clickup.config.AuthInterceptor;

/**
 * Sécurité : l'intercepteur doit bloquer (401) toute requête /api/** sans session,
 * sauf l'inscription, et ne laisser passer que les requêtes avec un userId en session.
 */
public class AuthInterceptorTest {

    private AuthInterceptor interceptor;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        interceptor = new AuthInterceptor();
        ReflectionTestUtils.setField(interceptor, "authEnabled", true);
        ReflectionTestUtils.setField(interceptor, "devUserId", 1L);
        response = new MockHttpServletResponse();
    }

    @Test
    void requeteSansSession_doitRenvoyer401() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/idees");

        boolean autorise = interceptor.preHandle(request, response, new Object());

        assertFalse(autorise);
        assertEquals(401, response.getStatus());
    }

    @Test
    void requeteSansSession_neDoitPasCreerDeSession() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/idees");

        interceptor.preHandle(request, response, new Object());

        assertNull(request.getSession(false), "Un visiteur non connecté ne doit pas recevoir de session");
    }

    @Test
    void sessionSansUserId_doitRenvoyer401() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/idees");
        request.setSession(new MockHttpSession()); // session vide (ex : après expiration des attributs)

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(401, response.getStatus());
    }

    @Test
    void sessionAvecUserId_doitLaisserPasser() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/idees");
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", 3L);
        request.setSession(session);

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals(200, response.getStatus());
    }

    @Test
    void inscriptionEnPost_doitResterPublique() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/utilisateurs");

        assertTrue(interceptor.preHandle(request, response, new Object()));
    }

    @Test
    void autreMethodeSurUtilisateurs_nEstPasPublique() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/utilisateurs");

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(401, response.getStatus());
    }

    @Test
    void sousRouteDeUtilisateurs_nEstPasPublique() {
        // seule l'URL exacte /api/utilisateurs est publique
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/utilisateurs/1");

        assertFalse(interceptor.preHandle(request, response, new Object()));
        assertEquals(401, response.getStatus());
    }

    @Test
    void authDesactivee_doitSimulerLUtilisateurDeDev() {
        ReflectionTestUtils.setField(interceptor, "authEnabled", false);
        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/idees/5");

        assertTrue(interceptor.preHandle(request, response, new Object()));
        assertEquals(1L, request.getSession(false).getAttribute("userId"));
    }
}
