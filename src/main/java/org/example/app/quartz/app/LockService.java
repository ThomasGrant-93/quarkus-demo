package org.example.app.quartz.app;

import io.smallrye.mutiny.Uni;

import java.time.Duration;

public interface LockService {
    record Token(String name, String holder, boolean acquired) {
    }

    Uni<Token> acquireLock(String name, Duration ttl);

    Uni<Void> releaseLock(Token token);
}
