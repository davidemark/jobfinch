package com.davidemark.jobsearch;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * WHAT IT PROVES: the application context starts, the migrations run and Hibernate
 * accepts the schema.
 * WHY IT EXISTS: it is the first thing that breaks when a dependency or a
 * configuration is wrong, and it catches that before any feature test does.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class JobSearchApplicationTests {

    @Test
    void contextLoads() {
    }
}
