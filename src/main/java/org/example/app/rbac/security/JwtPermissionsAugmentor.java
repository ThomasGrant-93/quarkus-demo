package org.example.app.rbac.security;

import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.SecurityIdentityAugmentor;
import io.quarkus.security.runtime.QuarkusSecurityIdentity;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.jetbrains.annotations.NotNull;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@ApplicationScoped
public class JwtPermissionsAugmentor implements SecurityIdentityAugmentor {

    @Override
    public int priority() {
        return 10;
    }

    @Override
    public Uni<SecurityIdentity> augment(@NotNull SecurityIdentity identity, AuthenticationRequestContext context) {
        if (!(identity.getPrincipal() instanceof JsonWebToken jwt)) {
            return Uni.createFrom().item(identity);
        }

        Set<String> perms = new HashSet<>();
        List<String> claim = jwt.getClaim("permissions");
        if (claim != null) perms.addAll(claim);


        SecurityIdentity newId = QuarkusSecurityIdentity.builder(identity)
                .addAttribute("permissions", perms)
                .build();

        return Uni.createFrom().item(newId);
    }
}
