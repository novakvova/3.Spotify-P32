package org.example.entities;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Короткоживучий одноразовий код, який бекенд передає фронтенду після
 * успішного Google-входу. Замість JWT у URL використовується саме цей код:
 *
 * <ul>
 *     <li>він одноразовий;</li>
 *     <li>живе 2–10 хвилин;</li>
 *     <li>у БД зберігається лише його SHA-256-хеш;</li>
 *     <li>не дає доступу до API, поки його не обміняють на JWT.</li>
 * </ul>
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "oauth_handoffs")
public class OAuthHandoffEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "code_hash", nullable = false, unique = true, length = 64)
    private String codeHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OAuthHandoffType type;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "google_sub", length = 255)
    private String googleSub;

    @Column(length = 100)
    private String email;

    @Column(name = "full_name", length = 120)
    private String fullName;

    @Column(length = 500)
    private String picture;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "consumed_at")
    private Instant consumedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
