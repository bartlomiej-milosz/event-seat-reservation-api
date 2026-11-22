package dev.bartlomiejmilosz.reservations;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.oracle.OracleContainer;
import org.testcontainers.utility.MountableFile;

@Testcontainers
abstract class OracleIntegrationTest {
  private static final String RUNTIME_PASSWORD = "runtimeTestPassword";

  @Container
  @SuppressWarnings("resource") // Testcontainers stops this shared container after the last test.
  static final OracleContainer oracle =
      new OracleContainer("gvenzl/oracle-free:23.26.4-slim-faststart")
          .withUsername("FLYWAY_APP")
          .withPassword("migrationTestPassword")
          .withEnv("SPRING_APP_PASSWORD", RUNTIME_PASSWORD)
          .withCopyFileToContainer(
              MountableFile.forHostPath("scripts/create-runtime-user.sh", 0755),
              "/container-entrypoint-initdb.d/create-runtime-user.sh");

  @DynamicPropertySource
  static void configureOracle(DynamicPropertyRegistry properties) {
    properties.add("spring.datasource.url", oracle::getJdbcUrl);
    properties.add("spring.datasource.password", () -> RUNTIME_PASSWORD);
    properties.add("spring.flyway.password", oracle::getPassword);
  }
}
