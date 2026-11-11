package dev.bartlomiejmilosz.reservations.sector;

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

class SectorControllerTest {
  private final SectorService service = mock(SectorService.class);
  private final MockMvc mvc =
      MockMvcBuilders.standaloneSetup(new SectorController(service)).build();

  @Test
  void returnsCreatedSector() throws Exception {
    when(service.createSector(2L, new CreateSectorRequestDto("FLOOR")))
        .thenReturn(new SectorResponseDto(2L, "FLOOR"));
    mvc.perform(
            post("/api/venues/2/sectors")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"code\":\"FLOOR\"}"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.code").value("FLOOR"));
  }

  @ParameterizedTest
  @MethodSource("invalidBodies")
  void rejectsInvalidSectorBeforeCallingTheService(String body) throws Exception {
    mvc.perform(post("/api/venues/2/sectors").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }

  static Stream<String> invalidBodies() {
    return Stream.of("{}", "{\"code\":\" \"}", "{\"code\":\"" + "X".repeat(25) + "\"}");
  }
}
