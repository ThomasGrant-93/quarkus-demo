package org.example.app.rbac.web;

import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.quarkus.security.PermissionsAllowed;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.example.app.rbac.app.PermissionService;
import org.example.app.rbac.domain.Permission;
import org.example.app.rbac.domain.Role;
import org.example.app.rbac.domain.UserPermission;
import org.example.app.rbac.domain.UserRole;
import org.example.app.rbac.dto.PermissionResponse;
import org.example.app.rbac.dto.RoleResponse;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Path("/api/rbac")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AdminResource {

    @Inject
    PermissionService permissionService;

    @WithSession
    @GET
    @Path("/roles")
    @PermissionsAllowed("users:read")
    public Uni<List<RoleResponse>> roles() {
        return Role.<Role>listAll()
                .map(roles ->
                        roles
                                .stream()
                                .map(RoleResponse::fromEntity)
                                .toList()
                );
    }

    @WithTransaction
    @POST
    @Path("/roles")
    @PermissionsAllowed("users:write")
    public Uni<RoleResponse> createRole(Map<String, String> body) {
        String code = Optional.ofNullable(body.get("code"))
                .map(String::trim).filter(s -> !s.isEmpty())
                .orElseThrow(() -> new BadRequestException("code is required"));
        return Role.<Role>find("code", code).firstResult()
                .flatMap(existing -> {
                    if (existing != null) {
                        return Uni.createFrom().failure(
                                new WebApplicationException("role already exists", Response.Status.CONFLICT));
                    }
                    Role r = new Role();
                    r.code = code;
                    r.name = Optional.ofNullable(body.get("name"))
                            .map(String::trim).filter(s -> !s.isEmpty()).orElse(code);
                    r.permissions = new java.util.HashSet<>();
                    return r.persist().replaceWith(r);
                })
                .map(RoleResponse::fromEntity);
    }


    @WithSession
    @GET
    @Path("/permissions")
    @PermissionsAllowed("users:read")
    public Uni<List<PermissionResponse>> perms() {
        return Permission.<Permission>listAll()
                .map(perms -> perms.stream()
                        .map(PermissionResponse::fromEntity)
                        .toList());
    }

    @WithTransaction
    @POST
    @Path("/permissions")
    @PermissionsAllowed("users:write")
    public Uni<PermissionResponse> createPerm(Map<String, String> body) {
        String code = Optional.ofNullable(body.get("code"))
                .map(String::trim).filter(s -> !s.isEmpty())
                .orElseThrow(() -> new BadRequestException("code is required"));

        return Permission.<Permission>find("code", code).firstResult()
                .flatMap(existing -> {
                    if (existing != null) {
                        return Uni.createFrom().failure(
                                new WebApplicationException("permission already exists", Response.Status.CONFLICT));
                    }
                    Permission p = new Permission();
                    p.code = code;
                    p.description = Optional.ofNullable(body.get("description")).orElse("");
                    return p.persist().replaceWith(p);
                })
                .map(PermissionResponse::fromEntity);
    }


    @WithTransaction
    @POST
    @Path("/roles/{roleId}/grant/{permId}")
    @PermissionsAllowed("users:write")
    public Uni<Response> grantPermToRole(@PathParam("roleId") Long roleId, @PathParam("permId") Long permId) {
        return Role.<Role>findById(roleId).flatMap(role ->
                Permission.<Permission>findById(permId).flatMap(permission -> {
                    if (role.permissions == null) role.permissions = new HashSet<>();
                    if (!role.permissions.contains(permission)) {
                        role.permissions.add(permission);
                        return role.persist().replaceWith(Response.noContent().build());
                    }
                    return Uni.createFrom().item(Response.noContent().build());
                }));
    }

    @WithTransaction
    @POST
    @Path("/users/{userId}/roles/{roleId}")
    @PermissionsAllowed("users:write")
    public Uni<Response> assignRole(@PathParam("userId") Long userId, @PathParam("roleId") Long roleId) {
        return UserRole.<UserRole>find("userId = ?1 and roleId = ?2", userId, roleId).firstResult()
                .flatMap(existing -> {
                    if (existing == null) { // уже поправлено
                        UserRole ur = new UserRole();
                        ur.userId = userId;
                        ur.roleId = roleId;
                        return ur.persist().replaceWith(ur);
                    }
                    return Uni.createFrom().nullItem();
                })
                .invoke(x -> permissionService.invalidateUser(userId))
                .replaceWith(Response.noContent().build());
    }


    @WithTransaction
    @POST
    @Path("/users/{userId}/perms/{permId}")
    @PermissionsAllowed("users:write")
    public Uni<Response> grantUserPerm(@PathParam("userId") Long userId, @PathParam("permId") Long permId) {
        return UserPermission.<UserPermission>find("userId = ?1 and permissionId = ?2", userId, permId).firstResult()
                .flatMap(existing -> {
                    if (existing == null) { // уже поправлено
                        UserPermission up = new UserPermission();
                        up.userId = userId;
                        up.permissionId = permId;
                        return up.persist().replaceWith(up);
                    }
                    return Uni.createFrom().nullItem();
                })
                .invoke(x -> permissionService.invalidateUser(userId))
                .replaceWith(Response.noContent().build());
    }


    @WithTransaction
    @DELETE
    @Path("/roles/{roleId}/grant/{permId}")
    @PermissionsAllowed("users:write")
    public Uni<Response> revokePermFromRole(@PathParam("roleId") Long roleId, @PathParam("permId") Long permId) {
        return Role.<Role>findById(roleId).flatMap(role ->
                Permission.<Permission>findById(permId).flatMap(permission -> {
                    if (role.permissions != null && role.permissions.remove(permission)) {
                        return role.persist().replaceWith(Response.noContent().build());
                    }
                    return Uni.createFrom().item(Response.noContent().build());
                }));
    }

    @WithTransaction
    @DELETE
    @Path("/users/{userId}/roles/{roleId}")
    @PermissionsAllowed("users:write")
    public Uni<Response> unassignRole(@PathParam("userId") Long userId, @PathParam("roleId") Long roleId) {
        return UserRole.delete("userId = ?1 and roleId = ?2", userId, roleId)
                .invoke(x -> permissionService.invalidateUser(userId))
                .replaceWith(Response.noContent().build());
    }

    @WithTransaction
    @DELETE
    @Path("/users/{userId}/perms/{permId}")
    @PermissionsAllowed("users:write")
    public Uni<Response> revokeUserPerm(@PathParam("userId") Long userId, @PathParam("permId") Long permId) {
        return UserPermission.delete("userId = ?1 and permissionId = ?2", userId, permId)
                .invoke(x -> permissionService.invalidateUser(userId))
                .replaceWith(Response.noContent().build());
    }
}
