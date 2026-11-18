package dev.bartlomiejmilosz.reservations.event;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class EventControllerTest {
  @Test
  void returnsEventSummaries() throws Exception {
    var eventServiceMock = mock(EventService.class);
    var gala =
        new EventResponseDto(
            1L, 2L, "Boxing night", OffsetDateTime.parse("2027-03-06T19:00:00+01:00"));
    when(eventServiceMock.listEvents()).thenReturn(List.of(gala));

    MockMvcBuilders.standaloneSetup(new EventController(eventServiceMock))
        .build()
        .perform(get("/api/events"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(1))
        .andExpect(jsonPath("$[0].name").value("Boxing night"));
  }

  @ParameterizedTest
  @ValueSource(
      strings = {
        "{}",
        "{\"venueId\":1,\"name\":\"Gala\",\"startsAt\":\"2000-01-01T10:00:00Z\"}",
        "{\"venueId\":0,\"name\":\"Gala\",\"startsAt\":\"2099-01-01T10:00:00Z\"}",
        "{\"venueId\":1,\"name\":\"Gala\",\"startsAt\":\"unparseable\"}"
      })
  void rejectsInvalidEventBeforeCallingTheService(String body) throws Exception {
    var service = mock(EventService.class);
    MockMvcBuilders.standaloneSetup(new EventController(service))
        .build()
        .perform(post("/api/events").contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest());
    verifyNoInteractions(service);
  }
}
