package org.example.app.common.http;

import jakarta.ws.rs.container.*;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.core.UriInfo;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Provider
public class RateLimitFilter implements ContainerRequestFilter {
    private record Window(long until, int cnt) {
    }

    private static final Map<String, Window> BUCKET = new ConcurrentHashMap<>();
    private static final int LIMIT = 10;
    private static final long WINDOW_SEC = 60;

    @Override
    public void filter(@NotNull ContainerRequestContext ctx) {
        UriInfo uri = ctx.getUriInfo();
        if (!uri.getPath().startsWith("api/v1/auth/login")) return;
        String ip = ctx.getHeaders().getFirst("X-Forwarded-For");
        if (ip == null) ip = ctx.getHeaderString("X-Real-IP");
        if (ip == null) ip = "local";
        long now = Instant.now().getEpochSecond();
        BUCKET.compute(ip, (k, w) -> {
            if (w == null || w.until <= now) return new Window(now + WINDOW_SEC, 1);
            if (w.cnt + 1 > LIMIT) {
                ctx.abortWith(jakarta.ws.rs.core.Response.status(429)
                        .entity(new ErrorResponse("rate_limit", "too many attempts", null)).build());
                return w;
            }
            return new Window(w.until, w.cnt + 1);
        });
    }
}
