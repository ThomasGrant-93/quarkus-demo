package org.example.app.rbac.dto;

import org.example.app.rbac.domain.Role;

public record RoleResponse(
        Long id,
        String code,
        String name
) {
    public static RoleResponse fromEntity(Role role) {
        if (role == null) {
            return null;
        }
        return new RoleResponse(role.getId(), role.code, role.name);
    }
}
