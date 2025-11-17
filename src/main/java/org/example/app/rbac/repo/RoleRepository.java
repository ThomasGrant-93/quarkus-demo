package org.example.app.rbac.repo; // ← замени на свой пакет

import io.quarkus.hibernate.reactive.panache.PanacheRepositoryBase;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import org.example.app.rbac.domain.Role;

import java.util.*;

@ApplicationScoped
public class RoleRepository implements PanacheRepositoryBase<Role, Long> {

    public Uni<List<Role>> findByIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) return Uni.createFrom().item(List.of());
        return list("id in ?1 order by code", ids);
    }

    public Uni<Role> findByCode(String code) {
        return find("code = ?1", code).firstResult();
    }

    public Uni<List<Role>> findByCodes(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) return Uni.createFrom().item(List.of());
        return list("code in ?1 order by code", codes);
    }

    public Uni<Set<String>> findPermissionsByRoleIds(Collection<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) return Uni.createFrom().item(Set.of());
        var ids = roleIds.stream().filter(Objects::nonNull).toList();

        return find(
                "select distinct p.code from Role r join r.permissions p where r.id in ?1 order by p.code",
                ids
        ).project(String.class).list()
                .map(LinkedHashSet::new);
    }

    public Uni<Set<String>> findPermissionsByRoleCodes(Collection<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) return Uni.createFrom().item(Set.of());
        var codes = roleCodes.stream().filter(Objects::nonNull).toList();

        return find(
                "select distinct p.code from Role r join r.permissions p where r.code in ?1 order by p.code",
                codes
        ).project(String.class).list()
                .map(LinkedHashSet::new);
    }
}
