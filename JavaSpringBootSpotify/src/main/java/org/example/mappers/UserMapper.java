package org.example.mappers;

import org.example.dtos.UserDto;
import org.example.entities.RoleEntity;
import org.example.entities.UserEntity;

import java.util.TreeSet;
import java.util.stream.Collectors;

public final class UserMapper {

    private UserMapper() {}

    public static UserDto toDto(UserEntity user) {
        return new UserDto(
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                user.getFullName(),
                user.getBirthDate(),
                user.getGender(),
                resolveImage(user.getImage()),
                user.getPremiumUntil(),
                user.getRoles().stream()
                        .map(RoleEntity::getName)
                        .collect(Collectors.toCollection(TreeSet::new)));
    }

    /**
     * Локальні аватари зберігаються як ім'я файлу, а Google-аватари — як
     * абсолютний URL. Тому префікс /uploads/medium/ додаємо лише до локальних.
     */
    private static String resolveImage(String image) {
        if (image == null || image.isBlank()) {
            return null;
        }
        if (image.startsWith("http://") || image.startsWith("https://")) {
            return image;
        }
        return "/uploads/medium/" + image;
    }
}