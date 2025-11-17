package org.example.app.rbac.security;

import io.quarkus.logging.Log;
import io.quarkus.security.identity.AuthenticationRequestContext;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.security.identity.SecurityIdentityAugmentor;
import io.quarkus.security.runtime.QuarkusSecurityIdentity;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.example.app.rbac.app.PermissionService;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@ApplicationScoped
public class DatabasePermissionsAugmentor implements SecurityIdentityAugmentor {
    @Inject
    PermissionService permissionService;

    @Override
    public int priority() {
        return 20;
    }


    @Override
    public Uni<SecurityIdentity> augment(@NotNull SecurityIdentity identity, AuthenticationRequestContext ctx) {
        if (!(identity.getPrincipal() instanceof JsonWebToken jwt)) {
            return Uni.createFrom().item(identity);
        }

        Long userId = null;

        try {
            userId = Long.valueOf(jwt.getSubject());
        } catch (Exception e) {
            Log.errorf("Permissions augment failed", e);
            throw e;
        }

        Set<String> existingAttr = identity.getAttribute("permissions");
        if (existingAttr == null) existingAttr = Collections.emptySet();

        Set<String> rolesFromToken = new HashSet<>(identity.getRoles());

        Set<String> finalExisting = existingAttr;
        return permissionService.resolvePermissionsForUser(userId, rolesFromToken)
                .map(dbPerms -> {
                    Set<String> merged = new HashSet<>(finalExisting);
                    if (dbPerms != null) merged.addAll(dbPerms);
                    return QuarkusSecurityIdentity.builder(identity)
                            .addAttribute("permissions", Collections.unmodifiableSet(merged))
                            .build();
                });
    }

}
