package org.example.app.auth.app;

import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.smallrye.jwt.auth.principal.JWTParser;
import io.smallrye.jwt.auth.principal.ParseException;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import org.eclipse.microprofile.jwt.JsonWebToken;
import org.example.app.auth.dto.*;
import org.example.app.rbac.app.JwtService;
import org.example.app.rbac.app.PasswordService;
import org.example.app.rbac.domain.Role;
import org.example.app.rbac.domain.UserPermission;
import org.example.app.rbac.repo.PermissionRepository;
import org.example.app.rbac.repo.RoleRepository;
import org.example.app.rbac.repo.UserPermissionRepository;
import org.example.app.rbac.repo.UserRoleRepository;
import org.example.app.user.domain.User;
import org.example.app.user.repo.UserRepository;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static jakarta.ws.rs.core.Response.Status.CONFLICT;
import static jakarta.ws.rs.core.Response.Status.UNAUTHORIZED;

@ApplicationScoped
@WithSession
public class AuthService {

    @Inject
    UserRepository userRepo;

    @Inject
    UserRoleRepository userRoleRepo;

    @Inject
    RoleRepository roleRepo;

    @Inject
    UserPermissionRepository userPermRepo;

    @Inject
    PermissionRepository permRepo;

    @Inject
    PasswordService passwordService;

    @Inject
    JwtService jwtService;

    @Inject
    JWTParser parser;

    @WithTransaction
    public Uni<MeResponse> register(@NotNull RegisterRequest request) {
        return userRepo.findByEmail(request.email())
                .onItem().ifNotNull().failWith(() -> new WebApplicationException("email_in_use", CONFLICT))
                .replaceWith(() -> {
                    User u = new User();
                    u.email = request.email();
                    u.fullName = request.fullName();
                    u.password = passwordService.hash(request.password());
                    u.role = "USER";
                    return u;
                })
                .flatMap(u -> userRepo.persist(u).replaceWith(u))
                .map(u -> new MeResponse(u.id, u.email, u.fullName, u.role));
    }

    @WithTransaction
    public Uni<TokenResponse> login(@NotNull LoginRequest request) {
        return userRepo.findByEmail(request.email()).onItem().ifNull().failWith(() -> new WebApplicationException("bad_credentials", UNAUTHORIZED)).flatMap(user -> {
            if (!passwordService.matches(request.password(), user.password)) {
                return Uni.createFrom().failure(new WebApplicationException("bad_credentials", UNAUTHORIZED));
            }
            return loadRolesAndPermsSequential(user.id).map(rp -> issueTokens(user, rp.roles, rp.perms));
        });
    }

    public Uni<TokenResponse> refresh(@NotNull RefreshRequest request) {
        final JsonWebToken token;
        try {
            token = parser.parse(request.refreshToken());
        } catch (ParseException e) {
            return Uni.createFrom().failure(new WebApplicationException("invalid_token", UNAUTHORIZED));
        }

        Object t = token.getClaim("token_type");
        if (t == null || !"refresh".equals(t.toString())) {
            return Uni.createFrom().failure(new WebApplicationException("invalid_token", UNAUTHORIZED));
        }

        Long userId = Long.valueOf(token.getSubject());
        return userRepo.findById(userId)
                .onItem().ifNull().failWith(() -> new WebApplicationException("user_not_found", UNAUTHORIZED))
                .flatMap(user -> loadRolesAndPermsSequential(user.id)
                        .map(rp -> issueTokens(user, rp.roles, rp.perms)));
    }

    private record RolesPerms(Set<String> roles, Set<String> perms) {
    }

    private Uni<RolesPerms> loadRolesAndPermsSequential(Long userId) {
        return userRoleRepo.findByUserId(userId)
                .flatMap(userRoles -> {
                    var roleIds = userRoles.stream().map(ur -> ur.roleId).toList();
                    if (roleIds.isEmpty()) return Uni.createFrom().item(List.<Role>of());
                    return roleRepo.findByIds(roleIds);
                })
                .map(roles -> roles.stream().map(r -> r.code).collect(Collectors.toUnmodifiableSet()))
                .flatMap(roleCodes -> userPermRepo.findByUserId(userId)
                        .flatMap(userPerms -> {
                            var permIds = userPerms.stream().map(UserPermission::getPermissionId).toList();
                            if (permIds.isEmpty()) {
                                return Uni.createFrom().item(new RolesPerms(roleCodes, java.util.Set.<String>of()));
                            }
                            return permRepo.findByIds(permIds)
                                    .map(perms -> new RolesPerms(
                                            roleCodes,
                                            perms.stream().map(p -> p.code).collect(java.util.stream.Collectors.toUnmodifiableSet())
                                    ));
                        })
                );
    }

    private @NotNull TokenResponse issueTokens(@NotNull User u, Set<String> roles, Set<String> explicitPerms) {
        String access = jwtService.buildAccessToken(u.id, u.email, u.fullName, new ArrayList<>(roles), new ArrayList<>(explicitPerms));
        String refresh = jwtService.buildRefreshToken(u.id, u.email);
        return new TokenResponse("Bearer", access, jwtService.accessTtlSeconds(), refresh, jwtService.refreshTtlSeconds());
    }
}
