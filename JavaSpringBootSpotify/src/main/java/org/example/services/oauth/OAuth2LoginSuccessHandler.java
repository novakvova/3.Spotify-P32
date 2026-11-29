package org.example.services.oauth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.exceptions.AuthException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;

/**
 * Після успішного Google callback не віддає JWT у URL.
 * Замість цього створює одноразовий код і редіректить на фронтенд.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private static final String CALLBACK_PATH = "/auth/google/callback";
    private static final String COMPLETE_PROFILE_PATH = "/auth/google/complete";

    private final OAuthAccountService accountService;
    private final OAuthHandoffService handoffService;

    @Value("${app.oauth2.frontend-base-url:http://localhost:5173}")
    private String frontendBaseUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        try {
            if (!(authentication.getPrincipal() instanceof OidcUser oidcUser)) {
                throw new IllegalStateException("OAuth2 principal is not OidcUser");
            }

            GoogleProfile profile = GoogleProfile.from(oidcUser);
            if (!profile.emailVerified()) {
                throw AuthException.oauthEmailNotVerified();
            }

            GoogleLoginResolution resolution = accountService.resolve(profile);

            String code;
            String path;
            if (resolution.isExistingUser()) {
                code = handoffService.issueLoginCode(resolution.existingUser().getId());
                path = CALLBACK_PATH;
            } else {
                code = handoffService.issueRegistrationCode(profile);
                path = COMPLETE_PROFILE_PATH;
            }

            redirect(response, path, "code", code);
        } catch (AuthException e) {
            log.warn("Google login rejected: {}", e.getCode());
            redirectError(response, e.getCode());
        } catch (Exception e) {
            log.error("Google login failed", e);
            redirectError(response, "OAUTH_FAILED");
        } finally {
            invalidateSession(request);
        }
    }

    private void redirect(HttpServletResponse response, String path, String param, String value)
            throws IOException {
        String url = UriComponentsBuilder.fromUriString(baseUrl())
                .path(path)
                .queryParam(param, value)
                .build()
                .encode()
                .toUriString();

        response.setHeader("Cache-Control", "no-store");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Referrer-Policy", "no-referrer");
        response.sendRedirect(url);
    }

    private void redirectError(HttpServletResponse response, String errorCode) throws IOException {
        redirect(response, "/login", "oauthError", errorCode);
    }

    private String baseUrl() {
        String base = frontendBaseUrl == null ? "" : frontendBaseUrl.trim();
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return base;
    }

    private static void invalidateSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            try {
                session.invalidate();
            } catch (IllegalStateException ignored) {
                // сесія вже invalidated
            }
        }
    }
}
