package org.example.app.rbac.domain;

import io.quarkus.hibernate.reactive.panache.PanacheEntityBase;
import jakarta.persistence.*;

@Entity
@Table(name = "user_roles", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "role_id"}))
@IdClass(UserRoleId.class)
public class UserRole extends PanacheEntityBase {
    @Id
    @Column(name = "user_id", nullable = false)
    public Long userId;

    @Id
    @Column(name = "role_id", nullable = false)
    public Long roleId;

    public UserRole() {}
}
