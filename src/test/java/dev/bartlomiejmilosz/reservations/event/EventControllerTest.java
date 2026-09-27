package dev.bartlomiejmilosz.reservations.event;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EventControllerTest {
  @Test
  void returnsEventSummaries() throws Exception {
    var eventServiceMock = mock(EventService.class);
    var gala =
        new EventResponse(
            1L, 2L, "Boxing night", OffsetDateTime.parse("2027-03-06T19:00:00+01:00"));
    when(eventServiceMock.getAllEvents()).thenReturn(List.of(gala));

    MockMvcBuilders.standaloneSetup(new EventController(eventServiceMock))
        .build()
        .perform(get("/api/events"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(jsonPath("$[0].name").value("Boxing night"));
  }
}
