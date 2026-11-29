package com.carbonx.notification.application.service;

import com.carbonx.notification.application.dto.StreamTicketResponse;
import com.carbonx.notification.application.model.StreamTicketPrincipal;
import com.carbonx.notification.application.port.out.StreamTicketStorePort;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class StreamTicketServiceTest {

    /** Same semantics as Redis GETDEL: the first read removes the key. */
    private static final class FakeStore implements StreamTicketStorePort {
        private final Map<String, StreamTicketPrincipal> values = new HashMap<>();
        private Duration savedTtl;

        @Override
        public void save(String ticket, StreamTicketPrincipal principal, Duration ttl) {
            values.put(ticket, principal);
            savedTtl = ttl;
        }

        @Override
        public StreamTicketPrincipal getAndDelete(String ticket) {
            return values.remove(ticket);
        }
    }

    @Test
    void ticketCarriesUserAndCompanyHas60SecondTtlAndIsConsumedOnce() {
        FakeStore store = new FakeStore();
        StreamTicketService service = new StreamTicketService(store);

        StreamTicketResponse issued = service.issueTicket(42L, 9L);

        assertThat(issued.ticket()).isNotBlank();
        assertThat(issued.expiresInSeconds()).isEqualTo(60);
        assertThat(store.savedTtl).isEqualTo(Duration.ofSeconds(60));
        assertThat(store.values).containsKey(issued.ticket());

        StreamTicketPrincipal consumed = service.consumeTicket(issued.ticket());
        assertThat(consumed).isEqualTo(StreamTicketPrincipal.of(42L, 9L));
        assertThat(store.values).isEmpty();
        assertThat(service.consumeTicket(issued.ticket())).isNull();
    }

    @Test
    void unknownTicketIsRejected() {
        assertThat(new StreamTicketService(new FakeStore()).consumeTicket("not-issued")).isNull();
    }
}
