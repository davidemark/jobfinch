package com.davidemark.jobsearch;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * WHAT IT PROVES: the application context starts.
 * WHY IT EXISTS: it is the first thing that breaks when a dependency or a
 * configuration is wrong, and it catches that before any feature test does.
 */
@SpringBootTest
class JobSearchApplicationTests {

    @Test
    void contextLoads() {
    }
}
