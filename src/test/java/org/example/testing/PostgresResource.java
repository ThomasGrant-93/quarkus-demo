package org.example.testing;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;
import org.testcontainers.containers.PostgreSQLContainer;

import java.util.Map;

public class PostgresResource implements QuarkusTestResourceLifecycleManager {
    private PostgreSQLContainer<?> postgres;

    @Override
    public Map<String, String> start() {
        postgres = new PostgreSQLContainer<>("postgres:17-alpine");
        postgres.withDatabaseName("quarkus")
                .withUsername("quarkus")
                .withPassword("quarkus");
        postgres.start();

        String reactiveUrl = String.format(
                "postgresql://%s:%d/%s",
                postgres.getHost(),
                postgres.getFirstMappedPort(),
                postgres.getDatabaseName()
        );

        return Map.of(
                "quarkus.datasource.\"primary\".db-kind", "postgresql",
                "quarkus.datasource.\"primary\".username", postgres.getUsername(),
                "quarkus.datasource.\"primary\".password", postgres.getPassword(),
                "quarkus.datasource.\"primary\".jdbc.url", postgres.getJdbcUrl(),
                "quarkus.datasource.\"primary\".reactive.url", reactiveUrl,
                "quarkus.flyway.\"primary\".migrate-at-start", "true",
                "quarkus.flyway.\"primary\".clean-at-start", "true",
                "%test.quarkus.scheduler.enabled", "false"
        );
    }

    @Override
    public void stop() {
        if (postgres != null) {
            postgres.close();
        }
    }
}
