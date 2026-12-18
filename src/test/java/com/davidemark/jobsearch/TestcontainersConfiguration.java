package com.davidemark.jobsearch;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * A real PostgreSQL for tests, started by Testcontainers (see docs/adr/0007).
 * Spring connects to it automatically, so no credentials are needed.
 *
 * WHY ONE SHARED CONTAINER: Spring keeps one application context per test setup, and a
 * container per context would leave several databases running at once, which is slow and
 * can fail on a small machine. The tests that write data clean up after themselves.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    static {
        POSTGRES.start();
    }

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return POSTGRES;
    }
}
