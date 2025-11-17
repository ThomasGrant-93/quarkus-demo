package org.example.app.common.http;

import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.client.ClientRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import org.jetbrains.annotations.NotNull;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Provider
public class IdempotencyFilter implements ClientRequestFilter {
    private static final String HDR = "Idempotency-Key";
    private static final Set<String> KEYS = ConcurrentHashMap.newKeySet();

    @Override
    public void filter(@NotNull ClientRequestContext ctx) {
        if ("POST".equalsIgnoreCase(ctx.getMethod())) {
            var key = ctx.getHeaderString(HDR);
            if (key != null && !key.isBlank()) {
                if (!KEYS.add(key)) {
                    ctx.abortWith(Response.status(409)
                            .entity(new ErrorResponse("duplicate", "duplicate request", null))
                            .build());
                }
            }
        }
    }
}
