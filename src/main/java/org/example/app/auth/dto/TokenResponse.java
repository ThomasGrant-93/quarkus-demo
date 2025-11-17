package org.example.app.auth.dto;

public record TokenResponse(
        String tokenType,
        String accessToken,
        long accessTtl,
        String refreshToken,
        long refreshTtl
) {
}
