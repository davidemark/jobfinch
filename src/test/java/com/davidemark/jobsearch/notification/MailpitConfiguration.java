package com.davidemark.jobsearch.notification;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;

/**
 * A real SMTP server for the tests that send email: Mailpit in a container, the same one used for
 * development (compose.yaml). The application is pointed at it, and the tests read what it received
 * through its web API. Only the tests that need it import this class (docs/adr/0013).
 */
@TestConfiguration(proxyBeanMethods = false)
public class MailpitConfiguration {

    private static final GenericContainer<?> MAILPIT =
            new GenericContainer<>("axllent/mailpit:v1.35.1").withExposedPorts(1025, 8025);

    static {
        MAILPIT.start();
    }

    @Bean
    DynamicPropertyRegistrar mailpitProperties() {
        return registry -> {
            registry.add("spring.mail.host", MAILPIT::getHost);
            registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));
        };
    }

    /** Address of Mailpit's web API, to read the messages it received. */
    public static String apiUrl() {
        return "http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(8025);
    }
}
