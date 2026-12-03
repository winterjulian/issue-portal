package de.winterjulian.issueportal;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "issue-portal.handoff.demo-enabled=false")
@AutoConfigureMockMvc
@Transactional
class HandoffDeliveryTest {
    @Autowired
    private IssueIntake intake;

    @Autowired
    private HandoffDelivery delivery;

    @Autowired
    private JdbcTemplate database;

    @Autowired
    private TestTickets tickets;

    @Autowired
    private MockMvc http;

    private UUID issueId;
    private UUID jobId;

    @BeforeEach
    void createPendingJob() {
        tickets.calls.clear();
        tickets.unavailable = false;
        database.update("UPDATE handoff_job SET next_attempt_at = 'infinity' WHERE delivered_at IS NULL");
        issueId = intake.receive("DEMO-12", "Water under the sink");
        jobId = database.queryForObject("SELECT id FROM handoff_job WHERE issue_id = ?", UUID.class, issueId);
    }

    @Test
    void recordsTicketAndSkipsDeliveredJob() throws Exception {
        http.perform(get("/api/issues/{issueId}", issueId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.issueId").value(issueId.toString()))
                .andExpect(jsonPath("$.status").value("RECEIVED"))
                .andExpect(jsonPath("$.ticketReference").doesNotExist());

        delivery.deliverNext();
        delivery.deliverNext();

        assertThat(tickets.calls).containsExactly(jobId);
        assertThat(storedTicket()).isEqualTo("TICKET-42");
        http.perform(get("/api/issues/{issueId}", issueId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.ticketReference").value("TICKET-42"))
                .andExpect(jsonPath("$.description").doesNotExist());
    }

    @Test
    void returnsNotFoundForUnknownIssue() throws Exception {
        http.perform(get("/api/issues/{issueId}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void retriesUnavailableTicketSystemWithSameJobId() {
        tickets.unavailable = true;

        delivery.deliverNext();
        delivery.deliverNext();

        assertThat(tickets.calls).containsExactly(jobId);
        assertThat(storedTicket()).isNull();

        tickets.unavailable = false;
        database.update("UPDATE handoff_job SET next_attempt_at = CURRENT_TIMESTAMP WHERE id = ?", jobId);
        delivery.deliverNext();

        assertThat(tickets.calls).containsExactly(jobId, jobId);
        assertThat(storedTicket()).isEqualTo("TICKET-42");
    }

    private String storedTicket() {
        return database.queryForObject(
                "SELECT ticket_reference FROM handoff_job WHERE id = ?", String.class, jobId);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TestAdapter {
        @Bean
        @Primary
        TestTickets testTickets() {
            return new TestTickets();
        }
    }

    static class TestTickets implements TicketGateway {
        private final java.util.List<UUID> calls = new java.util.ArrayList<>();
        private boolean unavailable;

        @Override
        public String submit(UUID jobId, String unitReference, String description) {
            assertThat(unitReference).isEqualTo("DEMO-12");
            assertThat(description).isEqualTo("Water under the sink");
            calls.add(jobId);
            if (unavailable) {
                throw new Unavailable("Offline");
            }
            return "TICKET-42";
        }
    }
}
