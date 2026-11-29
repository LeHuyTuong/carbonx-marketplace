package com.carbonx.notification.api;

import com.carbonx.notification.application.dto.StreamTicketResponse;
import com.carbonx.notification.application.model.StreamTicketPrincipal;
import com.carbonx.notification.application.port.in.NotificationQueryUseCase;
import com.carbonx.notification.application.port.in.NotificationStreamUseCase;
import com.carbonx.notification.application.port.in.StreamTicketUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class NotificationControllerTest {

    @Mock
    private StreamTicketUseCase tickets;
    @Mock
    private NotificationStreamUseCase streams;
    @Mock
    private NotificationQueryUseCase queries;
    @InjectMocks
    private NotificationController controller;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void missingIdentityHeadersGet401() throws Exception {
        mvc.perform(post("/api/v1/notifications/stream-ticket"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(tickets);
    }

    @Test
    void validIdentityHeadersIssueTicketWithNoStore() throws Exception {
        when(tickets.issueTicket(42L, 9L)).thenReturn(new StreamTicketResponse("ticket-1", 60));

        mvc.perform(post("/api/v1/notifications/stream-ticket")
                        .header("X-User-Id", "42")
                        .header("X-Company-Id", "9")
                        .header("X-User-Email", "user@carbonx.vn")
                        .header("X-User-Role", "ROLE_COMPANY"))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.ticket").value("ticket-1"))
                .andExpect(jsonPath("$.expiresInSeconds").value(60))
                .andExpect(header().string("Cache-Control", containsString("no-store")));
    }

    @Test
    void validTicketOpensEventStreamForBothRecipients() throws Exception {
        when(tickets.consumeTicket("ticket-1")).thenReturn(StreamTicketPrincipal.of(42L, 9L));
        SseEmitter emitter = new SseEmitter(60_000L);
        when(streams.open(42L, 9L, null)).thenReturn(emitter);

        MvcResult async = mvc.perform(get("/api/v1/notifications/stream").param("ticket", "ticket-1"))
                .andReturn();
        emitter.complete();
        mvc.perform(asyncDispatch(async))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/event-stream")));
    }

    @Test
    void consumedTicketIsRejected() throws Exception {
        when(tickets.consumeTicket("ticket-1")).thenReturn(null);

        mvc.perform(get("/api/v1/notifications/stream").param("ticket", "ticket-1"))
                .andExpect(status().isUnauthorized());
        verifyNoInteractions(streams);
    }

    @Test
    void staleLastEventIdSendsStopFrameToEventSource() throws Exception {
        when(tickets.consumeTicket("ticket-1")).thenReturn(StreamTicketPrincipal.of(42L, 9L));
        when(queries.createdAtOf(42L, 9L, 7L))
                .thenReturn(Optional.of(Instant.now().minus(Duration.ofDays(31))));

        mvc.perform(get("/api/v1/notifications/stream")
                        .param("ticket", "ticket-1")
                        .header("Last-Event-ID", "7")
                        .header("Accept", MediaType.TEXT_EVENT_STREAM_VALUE))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/event-stream")))
                .andExpect(content().string(containsString("event: stop")))
                .andExpect(content().string(containsString("\"reason\":\"gap\"")));
        verifyNoInteractions(streams);
    }

    @Test
    void staleLastEventIdStillReturns204ForNonSseClient() throws Exception {
        when(tickets.consumeTicket("ticket-1")).thenReturn(StreamTicketPrincipal.of(42L, 9L));
        when(queries.createdAtOf(42L, 9L, 7L))
                .thenReturn(Optional.of(Instant.now().minus(Duration.ofDays(31))));

        mvc.perform(get("/api/v1/notifications/stream")
                        .param("ticket", "ticket-1")
                        .header("Last-Event-ID", "7"))
                .andExpect(status().isNoContent());
        verifyNoInteractions(streams);
    }
}
