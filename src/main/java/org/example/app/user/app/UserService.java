package org.example.app.user.app;

import io.quarkus.hibernate.reactive.panache.PanacheQuery;
import io.quarkus.hibernate.reactive.panache.common.WithSession;
import io.quarkus.hibernate.reactive.panache.common.WithTransaction;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.example.app.common.Normalizers;
import org.example.app.user.dto.User;
import org.example.app.user.repo.UserRepository;
import org.example.app.common.PageResult;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;

import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

@ApplicationScoped
public class UserService {

    @Inject
    UserRepository repo;

    @WithSession
    public Uni<PageResult<User>> list(int pagination, int size, String sort) {
        var page = Page.of(Math.max(pagination, 0), Math.min(Math.max(size, 1), 100));
        var sorting = parseSort(sort);

        PanacheQuery<org.example.app.user.domain.User> base = repo.findAll(sorting);
        PanacheQuery<org.example.app.user.domain.User> paged = repo.findAll(sorting).page(page);

        return base.count()
                .flatMap(total ->
                        paged.list().map(list ->
                                new PageResult<>(
                                        list.stream().map(this::toDto).toList(),
                                        total
                                )
                        )
                );
    }

    @WithSession
    public Uni<User> get(Long id) {
        return repo.findById(id).map(this::toDto);
    }

    @WithTransaction
    public Uni<User> create(@NotNull User dto) {
        var email = Normalizers.email(dto.email());
        return ensureEmailFree(email, Optional.empty())
                .map(v -> {
                    var entity = new org.example.app.user.domain.User();
                    entity.email = email;
                    entity.fullName = dto.fullName();
                    return entity;
                })
                .flatMap(user -> repo.persist(user).replaceWith(user))
                .map(this::toDto);
    }

    @WithTransaction
    public Uni<User> update(Long id, @NotNull User dto) {
        var email = Normalizers.email(dto.email());
        return repo.findById(id)
                .flatMap(entity -> {
                    boolean emailChanged = !entity.email.equals(email);
                    Uni<Void> checkUni = emailChanged
                            ? ensureEmailFree(email, Optional.of(id))
                            : Uni.createFrom().voidItem();

                    return checkUni.replaceWith(entity);
                })
                .map(entity -> {
                    entity.email = email;
                    entity.fullName = dto.fullName();
                    return entity;
                })
                .map(this::toDto); // dirty checking сохранит при коммите реактивной транзакции
    }

    @WithTransaction
    public Uni<Void> delete(Long id) {
        return repo.deleteById(id)
                .flatMap(deleted -> deleted
                        ? Uni.createFrom().voidItem()
                        : Uni.createFrom().failure(new NoSuchElementException("user_not_found")));
    }

    private Uni<Void> ensureEmailFree(String email, Optional<Long> excludeId) {
        return repo.findByEmail(email).flatMap(found -> {
            if (found == null) return Uni.createFrom().voidItem();
            if (excludeId.isPresent() && Objects.equals(found.id, excludeId.get())) {
                return Uni.createFrom().voidItem();
            }
            return Uni.createFrom().failure(new IllegalStateException("email_in_use"));
        });
    }

    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) return Sort.by("id").ascending();
        var parts = sort.split(",", 2);
        var by = parts[0].trim();
        var desc = parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim());
        return desc ? Sort.by(by).descending() : Sort.by(by).ascending();
    }

    @Contract("_ -> new")
    private @NotNull User toDto(org.example.app.user.domain.@NotNull User e) {
        return new User(e.id, e.email, e.fullName);
    }
}
