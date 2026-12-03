package org.example.entities;

/**
 * Призначення одноразового OAuth-коду.
 */
public enum OAuthHandoffType {
    /** Код обмінюється на JWT для вже існуючого користувача. */
    LOGIN,
    /** Код веде на сторінку "Розкажіть про себе" для нового Google-користувача. */
    REGISTRATION
}
