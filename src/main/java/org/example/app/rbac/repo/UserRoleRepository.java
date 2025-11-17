package org.example.app.rbac.repo;

import io.quarkus.hibernate.reactive.panache.PanacheRepositoryBase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.example.app.rbac.domain.UserRole;
import org.example.app.rbac.domain.UserRoleId;

import java.util.List;
import java.util.Objects;

@ApplicationScoped
public class UserRoleRepository implements PanacheRepositoryBase<UserRole, UserRoleId> {
    public Uni<List<UserRole>> findByUserId(Long userId) {
        return list("userId", userId);
    }

    public Uni<Long> deleteAllByUserId(Long userId) {
        return delete("userId", userId);
    }

    public Uni<Boolean> exists(Long userId, Long roleId) {
        return find("userId = ?1 and roleId = ?2", userId, roleId).firstResult()
                .map(Objects::nonNull);
    }
}
