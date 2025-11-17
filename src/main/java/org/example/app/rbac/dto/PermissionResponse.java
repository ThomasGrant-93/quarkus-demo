package org.example.app.rbac.dto;

import org.example.app.rbac.domain.Permission;

public record PermissionResponse(
        Long id,
        String code,
        String description
) {
    public static PermissionResponse fromEntity(Permission permission) {
        if (permission == null) {
            return null;
        }
        return new PermissionResponse(permission.getId(), permission.code, permission.description);
    }
}
