package dev.bartlomiejmilosz.reservations;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CatalogApiIT extends OracleIntegrationTest {
  @LocalServerPort int port;
  @Autowired JdbcTemplate sql;
  private RestClient api;
  private final OffsetDateTime startsAt = OffsetDateTime.now().plusDays(7).withNano(123456000);

  @BeforeEach
  void connect() {
    api = RestClient.create("http://127.0.0.1:" + port + "/api");
  }

  @Test
  void newEventsIncludeOnlyTheirVenuesSeatsAtCreationTime() {
    long arena = venue("North Arena");
    long hall = venue("South Hall");
    assertThat(ids(get("/venues"))).containsSubsequence(arena, hall);
    assertThat(get("/venues/" + arena + "/sectors").size()).isZero();
    assertThat(get("/venues/" + arena + "/seats").size()).isZero();

    sector(arena, "UPPER");
    sector(arena, "FLOOR");
    sector(hall, "FLOOR");
    var sectors = get("/venues/" + arena + "/sectors");
    assertThat(sectors.values())
        .extracting(node -> node.get("code").asString())
        .containsExactly("FLOOR", "UPPER");

    long upper = seat(arena, "UPPER", "A", 1);
    long tenth = seat(arena, "FLOOR", "A", 10);
    long second = seat(arena, "FLOOR", "A", 2);
    seat(hall, "FLOOR", "A", 2);
    assertThat(ids(get("/venues/" + arena + "/seats"))).containsExactly(second, tenth, upper);

    long first = event(arena, "Evening", startsAt);
    long laterSeat = seat(arena, "FLOOR", "B", 1);
    long next = event(arena, "Matinee", startsAt.minusHours(5));
    assertThat(ids(get("/events"))).containsSubsequence(next, first);
    assertThat(ids(available(first))).containsExactly(second, tenth, upper);
    assertThat(ids(available(next))).containsExactly(second, tenth, laterSeat, upper);
  }

  @Test
  void emptyVenueRollsBackEventAndCanBeRetriedAfterAddingSeats() {
    long venue = venue("Empty venue");
    var request = eventBody(venue, "Opening", startsAt);
    assertProblem(post("/events", request), 422, "at least one seat");
    assertThat(
            sql.queryForObject(
                "SELECT COUNT(*) FROM events WHERE venue_id = ?", Integer.class, venue))
        .isZero();
    sector(venue, "FLOOR");
    long seat = seat(venue, "FLOOR", "A", 1);
    assertThat(ids(available(event(venue, "Opening", startsAt)))).containsExactly(seat);
  }

  @Test
  void returnsProblemDetailsForMissingParentsAndDuplicateSectors() {
    long arena = venue("Arena");
    sector(arena, "LOWER");
    var sectorBody = Map.of("code", "LOWER");
    var seatBody = Map.of("sectorCode", "LOWER", "rowLabel", "A", "seatNumber", 1);
    assertProblem(post("/venues/" + arena + "/sectors", sectorBody), 409, "already exists");
    long hall = venue("Hall");
    assertProblem(post("/venues/" + hall + "/seats", seatBody), 422, "Sector");
    assertProblem(post("/venues/-987/seats", seatBody), 404, "Venue");
    assertProblem(post("/venues/-987/sectors", sectorBody), 404, "Venue");
    assertProblem(request(api.get().uri("/venues/-987/seats")), 404, "Venue");
    assertProblem(request(api.get().uri("/venues/-987/sectors")), 404, "Venue");
    assertProblem(request(api.get().uri("/events/-987/seats")), 404, "Event");
    assertProblem(post("/events", eventBody(987654321, "Missing", startsAt)), 422, "Venue");
  }

  @Test
  void invalidBodiesReturnBadRequestAndDoNotCreateSeats() {
    long arena = venue("Validation Arena");
    sector(arena, "LOWER");
    assertProblem(post("/venues", Map.of("name", "", "city", "Warsaw")), 400, "Invalid request");
    assertProblem(
        post(
            "/venues/" + arena + "/seats",
            Map.of("sectorCode", "LOWER", "rowLabel", "A", "seatNumber", 1.5)),
        400,
        "read request");
    assertThat(ids(get("/venues/" + arena + "/seats"))).isEmpty();
  }

  @Test
  void concurrentSeatCreationReturnsOneCreatedAndOneConflict() throws Exception {
    long venue = venue("Ringside");
    sector(venue, "RING");
    var start = new CyclicBarrier(2);
    Callable<Reply> create =
        () -> {
          start.await(10, TimeUnit.SECONDS);
          return post(
              "/venues/" + venue + "/seats",
              Map.of("sectorCode", "RING", "rowLabel", "A", "seatNumber", 12));
        };
    try (var workers = Executors.newFixedThreadPool(2)) {
      var first = workers.submit(create);
      var second = workers.submit(create);
      var replies = List.of(first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS));
      assertThat(replies).extracting(Reply::status).containsExactlyInAnyOrder(201, 409);
      assertProblem(
          replies.stream().filter(reply -> reply.status == 409).findFirst().orElseThrow(),
          409,
          "Seat");
    }
    assertThat(get("/venues/" + venue + "/seats").size()).isOne();
  }

  @Test
  void activeAndReleasedItemsAreScopedToOneHistoricalEvent() {
    sql.update("INSERT INTO venues (id, name, city) VALUES (-1, 'Historic Arena', 'Warsaw')");
    sql.update("INSERT INTO sectors (venue_id, code) VALUES (-1, 'FLOOR')");
    sql.update(
        "INSERT INTO seats (id, venue_id, sector_code, row_label, seat_number) VALUES (-3, -1, 'FLOOR', 'A', 1)");
    for (long eventId : List.of(-1L, -2L)) {
      sql.update(
          "INSERT INTO events (id, venue_id, name, starts_at) VALUES (?, -1, 'Historic bout', TIMESTAMP '2015-05-02 18:00:00 -07:00')",
          eventId);
      sql.update(
          "INSERT INTO event_seats (event_id, seat_id, venue_id) VALUES (?, -3, -1)", eventId);
    }
    sql.update("INSERT INTO customers (id, display_name) VALUES (-1, 'Fan')");
    sql.update("INSERT INTO reservations (id, customer_id, event_id) VALUES (-1, -1, -1)");
    sql.update(
        "INSERT INTO reservation_items (reservation_id, event_id, seat_id) VALUES (-1, -1, -3)");
    assertThat(ids(available(-1))).isEmpty();
    assertThat(ids(available(-2))).containsExactly(-3L);
    assertThat(ids(get("/venues/-1/seats"))).containsExactly(-3L);
    sql.update("UPDATE reservation_items SET released_at = SYSTIMESTAMP WHERE reservation_id = -1");
    assertThat(ids(available(-1))).containsExactly(-3L);
  }

  private long venue(String name) {
    var response = created("/venues", Map.of("name", name, "city", "Warsaw"));
    assertThat(response.get("name").asString()).isEqualTo(name);
    assertThat(response.get("city").asString()).isEqualTo("Warsaw");
    return response.get("id").asLong();
  }

  private void sector(long venueId, String code) {
    var response = created("/venues/" + venueId + "/sectors", Map.of("code", code));
    assertThat(response.get("venueId").asLong()).isEqualTo(venueId);
    assertThat(response.get("code").asString()).isEqualTo(code);
  }

  private long seat(long venueId, String code, String row, int number) {
    var response =
        created(
            "/venues/" + venueId + "/seats",
            Map.of("sectorCode", code, "rowLabel", row, "seatNumber", number));
    assertThat(response.get("venueId").asLong()).isEqualTo(venueId);
    assertThat(response.get("sectorCode").asString()).isEqualTo(code);
    assertThat(response.get("rowLabel").asString()).isEqualTo(row);
    assertThat(response.get("seatNumber").asInt()).isEqualTo(number);
    return response.get("id").asLong();
  }

  private long event(long venueId, String name, OffsetDateTime time) {
    var response = created("/events", eventBody(venueId, name, time));
    assertThat(response.get("venueId").asLong()).isEqualTo(venueId);
    assertThat(response.get("name").asString()).isEqualTo(name);
    assertThat(OffsetDateTime.parse(response.get("startsAt").asString()).toInstant())
        .isEqualTo(time.toInstant());
    return response.get("id").asLong();
  }

  private Map<String, Object> eventBody(long venueId, String name, OffsetDateTime time) {
    return Map.of("venueId", venueId, "name", name, "startsAt", time.toString());
  }

  private JsonNode available(long eventId) {
    return get("/events/" + eventId + "/seats");
  }

  private List<Long> ids(JsonNode list) {
    return list.values().stream().map(node -> node.get("id").asLong()).toList();
  }

  private void assertProblem(Reply reply, int status, String detail) {
    assertThat(reply.status).as(reply.body.toString()).isEqualTo(status);
    assertThat(reply.type).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON);
    assertThat(reply.body.get("status").asInt()).isEqualTo(status);
    assertThat(reply.body.get("detail").asString()).contains(detail);
  }

  private JsonNode get(String path) {
    var reply = request(api.get().uri(path));
    assertThat(reply.status).as(reply.body.toString()).isEqualTo(200);
    return reply.body;
  }

  private JsonNode created(String path, Object body) {
    var reply = post(path, body);
    assertThat(reply.status).as(reply.body.toString()).isEqualTo(201);
    return reply.body;
  }

  private Reply post(String path, Object body) {
    return request(api.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(body));
  }

  private Reply request(RestClient.RequestHeadersSpec<?> request) {
    return request.exchange((sent, response) ->
        new Reply(
            response.getStatusCode().value(),
            response.getHeaders().getContentType(),
            response.bodyTo(JsonNode.class)));
  }

  private record Reply(int status, MediaType type, JsonNode body) {}
}
