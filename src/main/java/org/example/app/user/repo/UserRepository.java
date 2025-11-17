package org.example.app.user.repo;

import io.quarkus.hibernate.reactive.panache.PanacheRepository;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.validation.constraints.NotBlank;
import org.example.app.user.domain.User;

@ApplicationScoped
public class UserRepository implements PanacheRepository<User> {
    public Uni<User> findByEmail(@NotBlank String email) {
        return find("email", email).firstResult();
    }

    public Uni<User> findById(@NotBlank String id) {
        return find("id", id).firstResult();
    }
}
