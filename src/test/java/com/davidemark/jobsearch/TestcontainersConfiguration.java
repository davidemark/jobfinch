package com.davidemark.jobsearch;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * A real PostgreSQL and a real Kafka for tests, started by Testcontainers (see docs/adr/0007).
 *
 * <p>WHY ONE SHARED CONTAINER: Spring keeps one application context per test setup, and a
 * container per context would leave several databases running at once, which is slow and
 * can fail on a small machine. The tests that write data clean up after themselves.
 *
 * <p>WHY THE CONTAINER IS NOT A SPRING BEAN: Spring Boot stops a container bean when its
 * context closes. The contexts are cached and closed together when the test JVM ends, so the
 * first one to close would stop the database under the others, and each of them would wait 30
 * seconds for a connection while closing (the JVM then needed 30 extra seconds to exit). Here
 * the container belongs to the JVM and only the connection settings are given to Spring.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");

    // The same image as in compose.yaml (docs/adr/0020). Kept for the life of the JVM, for the
    // same reason as the database.
    private static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.4.0");

    static {
        POSTGRES.start();
        KAFKA.start();
    }

    /**
     * Freezes the Kafka container, as if the broker were down (it does not answer, and keeps its
     * data). The same container must be started again with {@link #resumeKafka()}: it keeps its
     * address, so the other tests are not affected.
     */
    static void pauseKafka() {
        withRetry(() -> KAFKA.getDockerClient().pauseContainerCmd(KAFKA.getContainerId()).exec());
    }

    static void resumeKafka() {
        withRetry(() -> KAFKA.getDockerClient().unpauseContainerCmd(KAFKA.getContainerId()).exec());
    }

    /**
     * The connection to the container engine can be closed while a test waits ("Broken pipe"),
     * so the first call after a long wait may fail. A second call opens a new connection.
     */
    private static void withRetry(Runnable call) {
        try {
            call.run();
        } catch (RuntimeException firstFailure) {
            call.run();
        }
    }

    @Bean
    DynamicPropertyRegistrar postgresProperties() {
        return registry -> {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
            registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        };
    }
}
