package org.example.services.oauth;

import lombok.RequiredArgsConstructor;
import org.example.entities.OAuthHandoffEntity;
import org.example.entities.OAuthHandoffType;
import org.example.exceptions.AuthException;
import org.example.repositories.IOAuthHandoffRepository;
import org.example.utils.TokenHash;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.Objects;

/**
 * Одноразові коди для передачі результату OAuth-входу з бекенду на фронтенд.
 *
 * <p><b>Навіщо це потрібно:</b> після Google callback браузер робить редірект
 * на фронтенд. Якщо передати туди JWT, він потрапить у URL, історію браузера,
 * логи та Referer. Тому бекенд передає лише короткоживучий одноразовий код,
 * який фронтенд одразу обмінює на JWT через POST-запит.</p>
 */
@Service
@RequiredArgsConstructor
public class OAuthHandoffService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final int CODE_BYTES = 32;

    private final IOAuthHandoffRepository repository;

    @Value("${app.oauth2.login-handoff-ttl-ms:120000}")
    private long loginTtlMs;

    @Value("${app.oauth2.registration-handoff-ttl-ms:600000}")
    private long registrationTtlMs;

    @Transactional
    public String issueLoginCode(Long userId) {
        Objects.requireNonNull(userId, "userId");

        cleanupExpired();

        String code = generateCode();
        OAuthHandoffEntity entry = new OAuthHandoffEntity();
        entry.setCodeHash(TokenHash.sha256Hex(code));
        entry.setType(OAuthHandoffType.LOGIN);
        entry.setUserId(userId);
        entry.setExpiresAt(Instant.now().plusMillis(loginTtlMs));
        repository.save(entry);
        return code;
    }

    @Transactional
    public String issueRegistrationCode(GoogleProfile profile) {
        cleanupExpired();

        String code = generateCode();
        OAuthHandoffEntity entry = new OAuthHandoffEntity();
        entry.setCodeHash(TokenHash.sha256Hex(code));
        entry.setType(OAuthHandoffType.REGISTRATION);
        entry.setGoogleSub(profile.subject());
        entry.setEmail(profile.email());
        entry.setFullName(profile.fullName());
        entry.setPicture(profile.picture());
        entry.setExpiresAt(Instant.now().plusMillis(registrationTtlMs));
        repository.save(entry);
        return code;
    }

    /**
     * Атомарно "спалює" код входу та повертає id користувача.
     */
    @Transactional
    public Long consumeLoginCode(String rawCode) {
        OAuthHandoffEntity entry = lockValidEntry(rawCode, OAuthHandoffType.LOGIN);
        if (entry.getUserId() == null) {
            throw AuthException.oauthCodeInvalid();
        }
        entry.setConsumedAt(Instant.now());
        return entry.getUserId();
    }

    /**
     * Атомарно "спалює" код реєстрації та повертає Google-профіль.
     */
    @Transactional
    public GoogleProfile consumeRegistrationCode(String rawCode) {
        OAuthHandoffEntity entry = lockValidEntry(rawCode, OAuthHandoffType.REGISTRATION);
        entry.setConsumedAt(Instant.now());
        return toProfile(entry);
    }

    /**
     * Повертає профіль для попереднього заповнення форми, не витрачаючи код.
     */
    @Transactional(readOnly = true)
    public GoogleProfile peekRegistrationCode(String rawCode) {
        OAuthHandoffEntity entry = repository.findByCodeHash(hash(rawCode))
                .orElseThrow(AuthException::oauthCodeInvalid);
        validate(entry, OAuthHandoffType.REGISTRATION);
        return toProfile(entry);
    }

    private OAuthHandoffEntity lockValidEntry(String rawCode, OAuthHandoffType expectedType) {
        OAuthHandoffEntity entry = repository.findByCodeHashForUpdate(hash(rawCode))
                .orElseThrow(AuthException::oauthCodeInvalid);
        validate(entry, expectedType);
        return entry;
    }

    private void validate(OAuthHandoffEntity entry, OAuthHandoffType expectedType) {
        if (entry.getConsumedAt() != null
                || !entry.getExpiresAt().isAfter(Instant.now())
                || entry.getType() != expectedType) {
            throw AuthException.oauthCodeInvalid();
        }
    }

    private GoogleProfile toProfile(OAuthHandoffEntity entry) {
        if (entry.getGoogleSub() == null || entry.getEmail() == null) {
            throw AuthException.oauthCodeInvalid();
        }
        return new GoogleProfile(
                entry.getGoogleSub(),
                entry.getEmail(),
                true,
                entry.getFullName(),
                entry.getPicture());
    }

    private String hash(String rawCode) {
        if (rawCode == null || rawCode.isBlank()) {
            throw AuthException.oauthCodeInvalid();
        }
        return TokenHash.sha256Hex(rawCode.trim());
    }

    private void cleanupExpired() {
        repository.deleteExpired(Instant.now());
    }

    private static String generateCode() {
        byte[] bytes = new byte[CODE_BYTES];
        RANDOM.nextBytes(bytes);
        return ENCODER.encodeToString(bytes);
    }
}
