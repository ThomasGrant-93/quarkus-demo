package org.example.app.common.http;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import org.jetbrains.annotations.NotNull;
import org.slf4j.MDC;

import java.io.IOException;
import java.util.UUID;

@Provider
public class RequestIdFilter implements ContainerRequestFilter, ContainerResponseFilter {
    private static final String HDR = "X-Request-Id";

    @Override
    public void filter(@NotNull ContainerRequestContext ctx) throws IOException {
        var id = ctx.getHeaderString(HDR);
        if (id == null || id.isBlank()) id = UUID.randomUUID().toString();
        MDC.put("traceId", id);
        ctx.getHeaders().putSingle(HDR, id);
    }

    @Override
    public void filter(ContainerRequestContext request, @NotNull ContainerResponseContext response) throws IOException {
        response.getHeaders().putSingle(HDR, String.valueOf(MDC.get("traceId")));
        MDC.remove("traceId");
    }
}
