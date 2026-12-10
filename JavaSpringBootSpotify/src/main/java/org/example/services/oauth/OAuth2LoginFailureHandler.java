package org.example.services.oauth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * Обробляє помилки OAuth-флоу (відмова користувача, невірний state тощо)
 * і повертає на сторінку входу з безпечним кодом помилки.
 */
@Slf4j
@Component
public class OAuth2LoginFailureHandler implements AuthenticationFailureHandler {

    @Value("${app.oauth2.frontend-base-url:http://localhost:5173}")
    private String frontendBaseUrl;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request,
                                        HttpServletResponse response,
                                        AuthenticationException exception) throws IOException {
        String errorCode = "OAUTH_FAILED";

        if (exception instanceof OAuth2AuthenticationException oauth2Exception) {
            String providerCode = oauth2Exception.getError().getErrorCode();
            log.warn("Google OAuth2 failure: {}", providerCode);
            if ("access_denied".equals(providerCode)) {
                errorCode = "ACCESS_DENIED";
            }
        } else {
            log.warn("Google OAuth2 failure", exception);
        }

        String url = UriComponentsBuilder.fromUriString(baseUrl())
                .path("/login")
                .queryParam("oauthError", errorCode)
                .build()
                .encode()
                .toUriString();

        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.sendRedirect(url);

        HttpSession session = request.getSession(false);
        if (session != null) {
            try {
                session.invalidate();
            } catch (IllegalStateException ignored) {
                // сесія вже invalidated
            }
        }
    }

    private String baseUrl() {
        String base = frontendBaseUrl == null ? "" : frontendBaseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }
}
