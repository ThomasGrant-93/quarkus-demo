package org.example.app.auth.dto;

public record MeResponse(
        Long id,
        String email,
        String fullName,
        String role
) {
}
