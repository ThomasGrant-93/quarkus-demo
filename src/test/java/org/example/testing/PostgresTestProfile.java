package org.example.testing;

import io.quarkus.test.junit.QuarkusTestProfile;

import java.util.Map;

public class PostgresTestProfile implements QuarkusTestProfile {
    @Override
    public String getConfigProfile() {
        return "test";
    }

    @Override
    public Map<String, String> getConfigOverrides() {
        return Map.of(
                "quarkus.flyway.clean-at-start", "true",
                "quarkus.flyway.clean-disabled", "false",
                "quarkus.flyway.migrate-at-start", "true"
        );
    }
}
