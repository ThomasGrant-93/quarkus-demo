package org.example.app.rbac.domain;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.*;

@Entity
@Table(name = "user_permissions", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "permission_id"}))
@IdClass(UserPermissionId.class)
public class UserPermission extends PanacheEntityBase {
    @Id
    @Column(name = "user_id", nullable = false)
    public Long userId;

    @Id
    @Column(name = "permission_id", nullable = false)
    public Long permissionId;

    public UserPermission() {
    }

    public Long getPermissionId() {
        return permissionId;
    }
}
