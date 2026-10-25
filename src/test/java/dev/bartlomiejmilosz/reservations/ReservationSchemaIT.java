package dev.bartlomiejmilosz.reservations;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.oracle.OracleContainer;
import org.testcontainers.utility.MountableFile;

@SpringBootTest
@Testcontainers
class ReservationSchemaIT {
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

  @Autowired DataSource dataSource;

  @Test
  void runtimeUserAccessesTheOwnerSchemaWithLimitedPrivileges() {
    var sql = new JdbcTemplate(dataSource);
    assertThat(sql.queryForObject("SELECT USER FROM DUAL", String.class)).isEqualTo("SPRING_APP");
    assertThat(
            sql.queryForObject(
                "SELECT SYS_CONTEXT('USERENV', 'CURRENT_SCHEMA') FROM DUAL", String.class))
        .isEqualTo("FLYWAY_APP");
    assertThat(sql.queryForList("SELECT PRIVILEGE FROM SESSION_PRIVS", String.class))
        .containsExactly("CREATE SESSION");
    assertThat(
            sql.queryForObject(
                "SELECT COUNT(*) FROM ALL_TAB_PRIVS WHERE GRANTEE = USER AND LOWER(TABLE_NAME) = 'flyway_schema_history'",
                Integer.class))
        .isZero();
  }

  @Test
  void onlyOneConcurrentClaimSucceedsUntilTheSeatIsReleased() throws Exception {
    var sql = new JdbcTemplate(dataSource);
    sql.update("INSERT INTO VENUES (ID, NAME, CITY) VALUES (1, 'Arena', 'Warsaw')");
    sql.update("INSERT INTO SECTORS (VENUE_ID, CODE) VALUES (1, 'Floor')");
    sql.update(
        "INSERT INTO SEATS (ID, VENUE_ID, SECTOR_CODE, ROW_LABEL, SEAT_NUMBER) VALUES (1, 1, 'Floor', 'A', 12)");
    sql.update("INSERT INTO CUSTOMERS (ID, DISPLAY_NAME) VALUES (1, 'Fan')");
    for (int id : new int[] {1, 2}) {
      sql.update(
          "INSERT INTO EVENTS (ID, VENUE_ID, NAME, STARTS_AT) VALUES (?, 1, 'Boxing night', SYSTIMESTAMP)",
          id);
      sql.update("INSERT INTO EVENT_SEATS (EVENT_ID, SEAT_ID, VENUE_ID) VALUES (?, 1, 1)", id);
      sql.update("INSERT INTO RESERVATIONS (ID, EVENT_ID, CUSTOMER_ID) VALUES (?, 1, 1)", id);
    }
    var start = new CyclicBarrier(2);
    try (var workers = Executors.newFixedThreadPool(2)) {
      var first = workers.submit(() -> claim(1, start));
      var second = workers.submit(() -> claim(2, start));
      assertThat(
              java.util.List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)))
          .containsExactlyInAnyOrder(true, false);
    }

    sql.update("INSERT INTO RESERVATIONS (ID, EVENT_ID, CUSTOMER_ID) VALUES (3, 2, 1)");
    sql.update(
        "INSERT INTO RESERVATION_ITEMS (RESERVATION_ID, EVENT_ID, SEAT_ID) VALUES (3, 2, 1)");
    assertThat(
            sql.update(
                "UPDATE RESERVATION_ITEMS SET RELEASED_AT = SYSTIMESTAMP WHERE EVENT_ID = 1"))
        .isOne();
    sql.update("INSERT INTO RESERVATIONS (ID, EVENT_ID, CUSTOMER_ID) VALUES (4, 1, 1)");
    sql.update(
        "INSERT INTO RESERVATION_ITEMS (RESERVATION_ID, EVENT_ID, SEAT_ID) VALUES (4, 1, 1)");
    assertThat(sql.queryForObject("SELECT COUNT(*) FROM RESERVATION_ITEMS", Integer.class))
        .isEqualTo(3);
  }

  private boolean claim(int reservationId, CyclicBarrier start) throws Exception {
    try (var connection = dataSource.getConnection();
        var statement =
            connection.prepareStatement(
                "INSERT INTO RESERVATION_ITEMS (RESERVATION_ID, EVENT_ID, SEAT_ID) VALUES (?, 1, 1)")) {
      connection.setAutoCommit(true);
      statement.setInt(1, reservationId);
      statement.setQueryTimeout(15);
      start.await(10, TimeUnit.SECONDS);
      statement.executeUpdate();
      return true;
    } catch (SQLException error) {
      if (error.getErrorCode() == 1 && error.getMessage().contains("UQ_ACTIVE_EVENT_SEAT")) {
        return false;
      }
      throw error;
    }
  }
}
