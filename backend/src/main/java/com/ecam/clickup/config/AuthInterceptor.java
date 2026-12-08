package com.ecam.clickup.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Value("${app.auth.enabled}")
    private boolean authEnabled;

    @Value("${app.auth.dev-user-id}")
    private Long devUserId;

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) {
        // Mode développement : on se fait passer pour l'utilisateur devUserId
        if (!authEnabled) {
            req.getSession(true).setAttribute("userId", devUserId);
            return true;
        }
        // L'inscription reste publique
        if (req.getRequestURI().equals("/api/utilisateurs") && req.getMethod().equals("POST")) {
            return true;
        }
        HttpSession session = req.getSession(false); // false = ne pas en créer
        if (session == null || session.getAttribute("userId") == null) {
            res.setStatus(401); // pas connecté
            return false;       // on arrête là, le controller n'est pas appelé
        }
        return true;
    }
}