package dev.bartlomiejmilosz.reservations.venue;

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

class VenueControllerTest {
  private final VenueService service = mock(VenueService.class);
  private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new VenueController(service)).build();

  @Test
  void returnsCreatedVenue() throws Exception {
    when(service.createVenue(new CreateVenueRequestDto("Arena", "Warsaw")))
        .thenReturn(new VenueResponseDto(5L, "Arena", "Warsaw"));
    mvc.perform(
            post("/api/venues")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Arena\",\"city\":\"Warsaw\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(5));
  }

  @ParameterizedTest
  @MethodSource("invalidBodies")
  void rejectsInvalidVenueBeforeCallingTheService(String body) throws Exception {
    mvc.perform(post("/api/venues").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  static Stream<String> invalidBodies() {
    return Stream.of(
        "{}",
        "{\"name\":\" \",\"city\":\"Warsaw\"}",
        "{\"name\":\"Arena\",\"city\":\"" + "X".repeat(121) + "\"}");
  }
}
