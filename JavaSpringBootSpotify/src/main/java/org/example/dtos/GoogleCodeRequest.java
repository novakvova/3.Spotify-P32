package org.example.dtos;

import jakarta.validation.constraints.NotBlank;

public record GoogleCodeRequest(
        @NotBlank(message = "Код входу обов'язковий")
        String code) {
}
