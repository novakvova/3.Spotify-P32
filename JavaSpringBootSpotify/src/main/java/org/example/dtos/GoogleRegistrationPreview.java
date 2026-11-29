package org.example.dtos;

/**
 * Дані Google-профілю для попереднього заповнення форми
 * "Розкажіть про себе".
 */
public record GoogleRegistrationPreview(
        String email,
        String fullName,
        String picture) {
}
