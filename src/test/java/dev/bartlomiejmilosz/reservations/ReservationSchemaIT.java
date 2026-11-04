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
    assertThat(sql.queryForObject("SELECT USER FROM dual", String.class)).isEqualTo("SPRING_APP");
    assertThat(
            sql.queryForObject(
                "SELECT SYS_CONTEXT('USERENV', 'CURRENT_SCHEMA') FROM dual", String.class))
        .isEqualTo("FLYWAY_APP");
    assertThat(sql.queryForList("SELECT privilege FROM session_privs", String.class))
        .containsExactly("CREATE SESSION");
    assertThat(
            sql.queryForObject(
                "SELECT COUNT(*) FROM all_tab_privs WHERE grantee = USER AND LOWER(table_name) = 'flyway_schema_history'",
                Integer.class))
        .isZero();
  }

  @Test
  void onlyOneConcurrentClaimSucceedsUntilTheSeatIsReleased() throws Exception {
    var sql = new JdbcTemplate(dataSource);
    sql.update("INSERT INTO venues (id, name, city) VALUES (1, 'Arena', 'Warsaw')");
    sql.update("INSERT INTO sectors (venue_id, code) VALUES (1, 'Floor')");
    sql.update(
        "INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number) VALUES (1, 1, 'Floor', 'A', 12)");
    sql.update("INSERT INTO customers (id, display_name) VALUES (1, 'Fan')");
    for (int id : new int[] {1, 2}) {
      sql.update(
          "INSERT INTO events (id, venue_id, name, starts_at) VALUES (?, 1, 'Boxing night', SYSTIMESTAMP)",
          id);
      sql.update("INSERT INTO event_seats (event_id, seat_id, venue_id) VALUES (?, 1, 1)", id);
      sql.update("INSERT INTO reservations (id, event_id, customer_id) VALUES (?, 1, 1)", id);
    }
    var start = new CyclicBarrier(2);
    try (var workers = Executors.newFixedThreadPool(2)) {
      var first = workers.submit(() -> claim(1, start));
      var second = workers.submit(() -> claim(2, start));
      assertThat(
              java.util.List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)))
          .containsExactlyInAnyOrder(true, false);
    }

    sql.update("INSERT INTO reservations (id, event_id, customer_id) VALUES (3, 2, 1)");
    sql.update(
        "INSERT INTO reservation_items (reservation_id, event_id, seat_id) VALUES (3, 2, 1)");
    assertThat(
            sql.update(
                "UPDATE reservation_items SET released_at = SYSTIMESTAMP WHERE event_id = 1"))
        .isOne();
    sql.update("INSERT INTO reservations (id, event_id, customer_id) VALUES (4, 1, 1)");
    sql.update(
        "INSERT INTO reservation_items (reservation_id, event_id, seat_id) VALUES (4, 1, 1)");
    assertThat(sql.queryForObject("SELECT COUNT(*) FROM reservation_items", Integer.class))
        .isEqualTo(3);
  }

  private boolean claim(int reservationId, CyclicBarrier start) throws Exception {
    try (var connection = dataSource.getConnection();
        var statement =
            connection.prepareStatement(
                "INSERT INTO reservation_items (reservation_id, event_id, seat_id) VALUES (?, 1, 1)")) {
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
