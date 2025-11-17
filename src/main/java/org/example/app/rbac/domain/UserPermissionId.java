package org.example.app.rbac.domain;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import jakarta.persistence.Embeddable;

@Embeddable
public class UserPermissionId implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long userId;
    private Long permissionId;

    public UserPermissionId() {}

    public UserPermissionId(Long userId, Long permissionId) {
        this.userId = userId;
        this.permissionId = permissionId;
    }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getPermissionId() { return permissionId; }
    public void setPermissionId(Long permissionId) { this.permissionId = permissionId; }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserPermissionId that)) return false;
        return Objects.equals(userId, that.userId)
                && Objects.equals(permissionId, that.permissionId);
    }
    @Override public int hashCode() { return Objects.hash(userId, permissionId); }
}
