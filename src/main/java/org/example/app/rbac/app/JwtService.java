package org.example.app.rbac.app;

import io.smallrye.jwt.build.Jwt;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@ApplicationScoped
public class JwtService {

    @ConfigProperty(name = "app.auth.access-ttl", defaultValue = "15m")
    Duration accessTtl;

    @ConfigProperty(name = "app.auth.refresh-ttl", defaultValue = "30d")
    Duration refreshTtl;

    @ConfigProperty(name = "mp.jwt.verify.issuer", defaultValue = "hello-quarkus")
    String issuer;

    @ConfigProperty(name = "app.auth.audience", defaultValue = "hello-api")
    String audience;

    public String buildAccessToken(Long userId,
                                   String email,
                                   String fullName,
                                   Collection<String> roles,
                                   Collection<String> explicitPermissions) {
        Instant now = Instant.now();

        Set<String> groups = sanitize(roles);
        Set<String> perms = sanitize(explicitPermissions);

        return Jwt.issuer(issuer)
                .audience(audience)
                .subject(String.valueOf(userId))
                .upn(email)
                .groups(groups)
                .claim("permissions", perms)
                .claim("name", fullName)
                .claim("token_type", "access")
                .issuedAt(now)
                .expiresAt(now.plus(accessTtl))
                .sign();
    }

    /**
     * Refresh-токен (минимальные клеймы, без ролей/пермишнов).
     */
    public String buildRefreshToken(Long userId, String email) {
        Instant now = Instant.now();
        return Jwt.issuer(issuer)
                .audience(audience)
                .subject(String.valueOf(userId))
                .upn(email)
                .claim("token_type", "refresh")
                .issuedAt(now)
                .expiresAt(now.plus(refreshTtl))
                .sign();
    }

    public long accessTtlSeconds() {
        return accessTtl.toSeconds();
    }

    public long refreshTtlSeconds() {
        return refreshTtl.toSeconds();
    }

    private static Set<String> sanitize(Collection<String> items) {
        if (items == null || items.isEmpty()) return Set.of();
        Set<String> out = new HashSet<>();
        for (String s : items) {
            if (s != null) {
                String t = s.trim();
                if (!t.isEmpty()) out.add(t);
            }
        }
        return Set.copyOf(out);
    }
}
