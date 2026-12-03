package org.example.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import org.example.entities.Gender;

import java.time.LocalDate;

/**
 * Завершення реєстрації Google-користувача: дані зі сторінки
 * "Розкажіть про себе".
 */
public record CompleteGoogleRegistrationRequest(
        @NotBlank(message = "Код реєстрації обов'язковий")
        String code,

        @NotBlank(message = "Введіть своє ім'я")
        @Size(max = 120, message = "Ім'я: до 120 символів")
        String fullName,

        @NotNull(message = "Виберіть дату народження")
        @Past(message = "Дата народження має бути в минулому")
        LocalDate birthDate,

        @NotNull(message = "Оберіть стать")
        Gender gender) {
}
