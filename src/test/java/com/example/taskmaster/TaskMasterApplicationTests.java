package com.example.taskmaster;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test — verifies the entire Spring application context wires up without errors
 * (every @Bean, @Component, @Service, @Repository, and @Configuration resolves its
 * dependencies correctly). This is often the fastest way to catch a missing bean or
 * circular dependency before it reaches production.
 *
 * @ActiveProfiles("test") points this at the in-memory H2 database (see
 * src/test/resources/application-test.properties) instead of the real PostgreSQL
 * instance, so `mvn test` never requires a running database to pass.
 */
@SpringBootTest
@ActiveProfiles("test")
class TaskMasterApplicationTests {

    @Test
    void contextLoads() {
    }

}
