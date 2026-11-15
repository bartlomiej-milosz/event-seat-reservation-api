package dev.bartlomiejmilosz.reservations.seat;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SeatControllerTest {
  private final SeatService service = mock(SeatService.class);
  private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new SeatController(service)).build();

  @Test
  void returnsCreatedSeat() throws Exception {
    when(service.createSeat(2L, new CreateSeatRequestDto("FLOOR", "A", 999999)))
        .thenReturn(new SeatResponseDto(5L, 2L, "FLOOR", "A", 999999));
    mvc.perform(
            post("/api/venues/2/seats")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"sectorCode\":\"FLOOR\",\"rowLabel\":\"A\",\"seatNumber\":999999}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.seatNumber").value(999999));
  }

  @ParameterizedTest
  @MethodSource("invalidBodies")
  void rejectsInvalidSeatBeforeCallingTheService(String body) throws Exception {
    mvc.perform(post("/api/venues/2/seats").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  static Stream<String> invalidBodies() {
    return Stream.of(
        "{}",
        "{\"sectorCode\":\"FLOOR\",\"rowLabel\":\" \",\"seatNumber\":1}",
        "{\"sectorCode\":\"FLOOR\",\"rowLabel\":\"" + "X".repeat(17) + "\",\"seatNumber\":1}",
        "{\"sectorCode\":\"" + "X".repeat(25) + "\",\"rowLabel\":\"A\",\"seatNumber\":1}",
        "{\"sectorCode\":\"FLOOR\",\"rowLabel\":\"A\",\"seatNumber\":0}",
        "{\"sectorCode\":\"FLOOR\",\"rowLabel\":\"A\",\"seatNumber\":1000000}",
        "{\"sectorCode\":\"FLOOR\",\"rowLabel\":\"A\",\"seatNumber\":null}");
  }
}
