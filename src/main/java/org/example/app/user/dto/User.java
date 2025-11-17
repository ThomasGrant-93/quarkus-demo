package org.example.app.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record User(
        Long id,
        @Email @NotBlank String email,
        @NotBlank String fullName
) {
}
