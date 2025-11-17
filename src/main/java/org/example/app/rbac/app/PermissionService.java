package org.example.app.rbac.app;

import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.example.app.rbac.domain.Permission;
import org.example.app.rbac.repo.PermissionRepository;
import org.example.app.rbac.repo.RoleRepository;
import org.example.app.rbac.repo.UserPermissionRepository;
import org.example.app.rbac.repo.UserRoleRepository;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static io.quarkus.hibernate.reactive.panache.Panache.withSession;

@ApplicationScoped
public class PermissionService {

    @Inject
    RoleRepository roleRepo;
    @Inject
    UserRoleRepository userRoleRepo;
    @Inject
    UserPermissionRepository userPermRepo;
    @Inject
    PermissionRepository permissionRepo;

    private final Map<Long, CacheEntry> userPermCache = new ConcurrentHashMap<>();
    private static final long USER_PERMS_TTL_SEC = 60;

    public Uni<Set<String>> resolvePermissionsForUser(Long userId, Set<String> tokenRoles) {
        if (userId == null) {
            return Uni.createFrom().item(Set.of());
        }

        CacheEntry cached = userPermCache.get(userId);
        if (cached != null && cached.expiresAt.isAfter(Instant.now())) {
            return Uni.createFrom().item(cached.perms);
        }

        return withSession(() ->
                userRoleRepo.findByUserId(userId) // Uni<List<UserRole>>
                        .flatMap(userRoles -> {
                            if (userRoles == null || userRoles.isEmpty()) {
                                return Uni.createFrom().item(new LinkedHashSet<String>());
                            }
                            List<Long> roleIds = userRoles.stream().map(ur -> ur.userId == null ? null : ur.roleId).filter(Objects::nonNull).toList();
                            if (roleIds.isEmpty()) {
                                return Uni.createFrom().item(new LinkedHashSet<String>());
                            }
                            return roleRepo.findPermissionsByRoleIds(roleIds) // Uni<Set<String>> (уникальные коды)
                                    .map(LinkedHashSet::new);
                        })
                        .flatMap(permsFromRoles -> {
                            if (tokenRoles == null || tokenRoles.isEmpty()) {
                                return Uni.createFrom().item(permsFromRoles);
                            }
                            return roleRepo.findPermissionsByRoleCodes(new ArrayList<>(tokenRoles))
                                    .onItem().ifNull().continueWith(Set.<String>of())
                                    .map(permsFromTokenRoles -> {
                                        permsFromRoles.addAll(permsFromTokenRoles);
                                        return permsFromRoles;
                                    });
                        })
                        .flatMap(permsSoFar -> userPermRepo.findByUserId(userId)
                                .flatMap(userPermLinks -> {
                                    if (userPermLinks == null || userPermLinks.isEmpty()) {
                                        return Uni.createFrom().item(permsSoFar);
                                    }
                                    List<Long> permIds = userPermLinks.stream().map(up -> up.permissionId).filter(Objects::nonNull).toList();
                                    if (permIds.isEmpty()) {
                                        return Uni.createFrom().item(permsSoFar);
                                    }
                                    return permissionRepo.findByIds(permIds) // Uni<List<Permission>>
                                            .map(permEntities -> {
                                                for (Permission p : permEntities) {
                                                    if (p != null && p.code != null) permsSoFar.add(p.code);
                                                }
                                                return permsSoFar;
                                            });
                                })
                        )
                        .map(perms -> {
                            Set<String> result = Collections.unmodifiableSet(perms);
                            userPermCache.put(userId, new CacheEntry(result, Instant.now().plusSeconds(USER_PERMS_TTL_SEC)));
                            return result;
                        })
        );
    }

    public void invalidateUser(Long userId) {
        userPermCache.remove(userId);
    }

    public void invalidateAll() {
        userPermCache.clear();
    }

    private record CacheEntry(Set<String> perms, Instant expiresAt) {
    }
}
