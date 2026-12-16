package com.davidemark.jobsearch;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;

/**
 * Checks the module boundaries decided in docs/adr (0002, 0005, 0006).
 *
 * WHAT IT PROVES: no module uses the internals of another, and there are no
 * dependency cycles between modules.
 * WHY IT EXISTS: Java itself does not stop a class from importing a class in
 * another module's sub-package, so without this test the boundaries would only
 * be a convention.
 */
class ModularityTests {

    private final ApplicationModules modules = ApplicationModules.of(JobSearchApplication.class);

    @Test
    void modulesRespectTheirBoundaries() {
        modules.verify();
    }

    @Test
    void theThreeModulesAreDetected() {
        // WHAT IT PROVES: the modules exist as the design says.
        // WHY: an empty or misnamed package would silently disable the check above.
        org.assertj.core.api.Assertions.assertThat(modules.stream().map(m -> m.getIdentifier().toString()))
                .containsExactlyInAnyOrder("ingestion", "matching", "notification");
    }
}
