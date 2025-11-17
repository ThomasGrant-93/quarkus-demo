package org.example.app.quartz.app;

import io.quarkus.hibernate.reactive.panache.Panache;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.example.app.quartz.domain.JobLock;
import org.example.app.quartz.repo.JobLockRepository;
import org.jetbrains.annotations.NotNull;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

@ApplicationScoped
public class TableLockService implements LockService {

    @Inject
    JobLockRepository repo;

    private static final int MAX_RETRIES = 3;

    @Override
    public Uni<Token> acquireLock(String name, Duration ttl) {
        final String holder = UUID.randomUUID().toString();
        final OffsetDateTime until = OffsetDateTime.now().plus(ttl);

        return tryAcquire(name, holder, until, 0);
    }

    private Uni<Token> tryAcquire(String name, String holder, OffsetDateTime until, int attempt) {
        return Panache.withTransaction(() ->
                        repo.findById(name).flatMap(current -> {
                            if (current == null) {
                                // нет записи — создаём новую
                                JobLock lock = new JobLock();
                                lock.name = name;
                                lock.holder = holder;
                                lock.untilTs = until;
                                // version = 0 автоматически
                                return repo.persist(lock).replaceWith(new Token(name, holder, true));
                            }
                            // есть запись
                            if (current.untilTs.isBefore(OffsetDateTime.now()) || current.untilTs.isEqual(OffsetDateTime.now())) {
                                // lock просрочен — захватываем заново
                                current.holder = holder;
                                current.untilTs = until;
                                // persist() не нужен, т.к. entity managed; flush произойдёт на коммите транзакции
                                return Uni.createFrom().item(new Token(name, holder, true));
                            } else {
                                // активный lock
                                return Uni.createFrom().item(new Token(name, holder, false));
                            }
                        })
                ).onFailure(t -> isOptimisticConflict(t))
                .recoverWithUni(t -> {
                    if (attempt + 1 >= MAX_RETRIES) {
                        return Uni.createFrom().item(new Token(name, holder, false));
                    }
                    // короткий ретрай
                    return tryAcquire(name, holder, until, attempt + 1);
                });
    }

    @Override
    public Uni<Void> releaseLock(Token token) {
        if (token == null || !token.acquired()) return Uni.createFrom().voidItem();

        return Panache.withTransaction(() ->
                repo.findById(token.name()).flatMap(found -> {
                    if (found == null) {
                        return Uni.createFrom().voidItem();
                    }
                    if (!token.holder().equals(found.holder)) {
                        // другой держатель — просто выходим
                        return Uni.createFrom().voidItem();
                    }
                    return repo.delete(found).replaceWithVoid();
                })
        );
    }

    private boolean isOptimisticConflict(@NotNull Throwable t) {
        // Hibernate Reactive кидает OptimisticLockException/StaleStateException/ConstraintViolation в разных сценариях
        String cls = t.getClass().getName();
        return cls.contains("OptimisticLock")
                || cls.contains("StaleState")
                || cls.contains("ConstraintViolation"); // на случай гонок индекса PK
    }
}
