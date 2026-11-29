package org.example.services.oauth;

import org.example.exceptions.AuthException;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.util.Locale;

/**
 * Нормалізований профіль Google, з яким працюють сервіси застосунку.
 * Відокремлює Spring Security / OIDC від бізнес-логіки.
 */
public record GoogleProfile(
        String subject,
        String email,
        boolean emailVerified,
        String fullName,
        String picture) {

    public static GoogleProfile from(OidcUser user) {
        String subject = trimToNull(user.getSubject());
        String email = normalizeEmail(user.getEmail());
        if (subject == null || email == null) {
            throw AuthException.oauthFailed();
        }

        String fullName = firstNonBlank(
                trimToNull(user.getFullName()),
                joinNames(user.getGivenName(), user.getFamilyName()),
                localPart(email));

        return new GoogleProfile(
                subject,
                email,
                Boolean.TRUE.equals(user.getEmailVerified()),
                truncate(fullName, 120),
                truncate(trimToNull(user.getPicture()), 500));
    }

    public static String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private static String normalizeEmail(String email) {
        String value = trimToNull(email);
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    private static String localPart(String email) {
        int at = email.indexOf('@');
        return at > 0 ? email.substring(0, at) : email;
    }

    private static String joinNames(String givenName, String familyName) {
        String given = trimToNull(givenName);
        String family = trimToNull(familyName);
        if (given == null && family == null) {
            return null;
        }
        return ((given == null ? "" : given) + " " + (family == null ? "" : family)).trim();
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
