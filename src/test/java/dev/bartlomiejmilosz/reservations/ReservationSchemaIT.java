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

@SpringBootTest
@Testcontainers
class ReservationSchemaIT {
  @Container
  static final OracleContainer oracle =
      new OracleContainer("gvenzl/oracle-free:23.26.4-slim-faststart");

  @DynamicPropertySource
  static void configureOracle(DynamicPropertyRegistry properties) {
    properties.add("spring.datasource.url", oracle::getJdbcUrl);
    properties.add("spring.datasource.username", oracle::getUsername);
    properties.add("spring.datasource.password", oracle::getPassword);
  }

  @Autowired DataSource dataSource;

  @Test
  void onlyOneConcurrentClaimSucceedsUntilTheSeatIsReleased() throws Exception {
    var sql = new JdbcTemplate(dataSource);
    sql.update("insert into venues (id, name, city) values (1, 'Arena', 'Warsaw')");
    sql.update("insert into sectors (venue_id, code) values (1, 'Floor')");
    sql.update(
        "insert into seats (id, venue_id, sector_code, row_label, seat_number) values (1, 1, 'Floor', 'A', 12)");
    sql.update("insert into customers (id, display_name) values (1, 'Fan')");
    for (int id : new int[] {1, 2}) {
      sql.update(
          "insert into events (id, venue_id, name, starts_at) values (?, 1, 'Boxing night', systimestamp)",
          id);
      sql.update("insert into event_seats (event_id, seat_id, venue_id) values (?, 1, 1)", id);
      sql.update("insert into reservations (id, event_id, customer_id) values (?, 1, 1)", id);
    }
    var start = new CyclicBarrier(2);
    try (var workers = Executors.newFixedThreadPool(2)) {
      var first = workers.submit(() -> claim(1, start));
      var second = workers.submit(() -> claim(2, start));
      assertThat(
              java.util.List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)))
          .containsExactlyInAnyOrder(true, false);
    }

    sql.update("insert into reservations (id, event_id, customer_id) values (3, 2, 1)");
    sql.update(
        "insert into reservation_items (reservation_id, event_id, seat_id) values (3, 2, 1)");
    assertThat(
            sql.update(
                "update reservation_items set released_at = systimestamp where event_id = 1"))
        .isOne();
    sql.update("insert into reservations (id, event_id, customer_id) values (4, 1, 1)");
    sql.update(
        "insert into reservation_items (reservation_id, event_id, seat_id) values (4, 1, 1)");
    assertThat(sql.queryForObject("select count(*) from reservation_items", Integer.class))
        .isEqualTo(3);
  }

  private boolean claim(int reservationId, CyclicBarrier start) throws Exception {
    try (var connection = dataSource.getConnection();
        var statement =
            connection.prepareStatement(
                "insert into reservation_items (reservation_id, event_id, seat_id) values (?, 1, 1)")) {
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
