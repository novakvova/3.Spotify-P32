package org.example.services;

import lombok.RequiredArgsConstructor;
import org.example.repositories.IUserRepository;
import org.springframework.stereotype.Component;

/**
 * Генерує унікальний username з email.
 *
 * <p>Використовується і класичною реєстрацією, і створенням акаунта через
 * Google, щоб обидва сценарії давали однакові usernames та не перевищували
 * обмеження колонки {@code users.username} (30 символів).</p>
 */
@Component
@RequiredArgsConstructor
public class UsernameGenerator {

    private static final int MAX_LENGTH = 30;
    private static final int BASE_MAX_LENGTH = 20;

    private final IUserRepository userRepository;

    public String generateUnique(String email) {
        String local = email == null ? "" : email.trim();
        int at = local.indexOf('@');
        if (at >= 0) {
            local = local.substring(0, at);
        }
        local = local.replaceAll("[^a-zA-Z0-9._-]", "");

        if (local.length() < 3) {
            local = "user" + local;
        }
        if (local.length() > BASE_MAX_LENGTH) {
            local = local.substring(0, BASE_MAX_LENGTH);
        }

        String candidate = local;
        int suffix = 1;
        while (userRepository.existsByUsername(candidate)) {
            String suffixValue = String.valueOf(++suffix);
            int allowed = MAX_LENGTH - suffixValue.length();
            String base = local.length() > allowed ? local.substring(0, allowed) : local;
            candidate = base + suffixValue;
        }
        return candidate;
    }
}
