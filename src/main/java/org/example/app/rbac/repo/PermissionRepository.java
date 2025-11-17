package org.example.app.rbac.repo;

import io.quarkus.hibernate.reactive.panache.PanacheRepository;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.example.app.rbac.domain.Permission;

import java.util.List;
import java.util.Set;

@ApplicationScoped
public class PermissionRepository implements PanacheRepository<Permission> {
    public Uni<List<Permission>> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Uni.createFrom().item(List.of());
        }
        return list("id in ?1 order by code", ids);
    }

    public Uni<List<Permission>> findUserPermissions(Long userId) {
        return list(
                "select p from User u join u.permissions p where u.id = ?1 order by p.code",
                userId
        );
    }

    public Uni<Permission> findByCode(String code) {
        return find("code = ?1", code).firstResult();
    }

    public Uni<List<Permission>> findByCodes(Set<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return Uni.createFrom().item(List.of());
        }
        return list("code in ?1 order by code", codes);
    }

}
