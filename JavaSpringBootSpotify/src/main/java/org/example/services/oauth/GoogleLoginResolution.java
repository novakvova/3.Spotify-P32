package org.example.services.oauth;

import org.example.entities.UserEntity;

/**
 * Результат перевірки Google-профілю:
 * або знайдено існуючого користувача, або треба показати "Розкажіть про себе".
 */
public record GoogleLoginResolution(UserEntity existingUser, GoogleProfile newProfile) {

    public static GoogleLoginResolution existing(UserEntity user) {
        return new GoogleLoginResolution(user, null);
    }

    public static GoogleLoginResolution registration(GoogleProfile profile) {
        return new GoogleLoginResolution(null, profile);
    }

    public boolean isExistingUser() {
        return existingUser != null;
    }
}
