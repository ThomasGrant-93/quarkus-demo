package org.example.app.rbac.repo;

import io.quarkus.hibernate.reactive.panache.PanacheRepositoryBase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.example.app.rbac.domain.UserPermission;
import org.example.app.rbac.domain.UserPermissionId;

import java.util.List;

@ApplicationScoped
public class UserPermissionRepository implements PanacheRepositoryBase<UserPermission, UserPermissionId> {
    public Uni<List<UserPermission>> findByUserId(Long userId) {
        return list("userId", userId);
    }

    public Uni<Long> deleteAllByUserId(Long userId) {
        return delete("userId", userId);
    }

    public Uni<Boolean> exists(Long userId, Long roleId) {
        return find("userId = ?1 and roleId = ?2", userId, roleId).firstResult()
                .map(ur -> ur != null);
    }
}
