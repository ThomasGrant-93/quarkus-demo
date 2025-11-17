package org.example.app.common.http;

public record ErrorResponse(String code, String message, String traceId) {
}
