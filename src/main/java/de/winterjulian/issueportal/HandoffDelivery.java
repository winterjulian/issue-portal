package de.winterjulian.issueportal;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class HandoffDelivery {
    private static final Logger log = LoggerFactory.getLogger(HandoffDelivery.class);

    private final JdbcTemplate database;
    private final TicketGateway tickets;

    HandoffDelivery(JdbcTemplate database, TicketGateway tickets) {
        this.database = database;
        this.tickets = tickets;
    }

    @Transactional
    public void deliverNext() {
        var jobs = database.query("""
                SELECT job.id, issue.unit_reference, issue.description
                FROM handoff_job job
                JOIN issue ON issue.id = job.issue_id
                WHERE job.delivered_at IS NULL AND job.next_attempt_at <= CURRENT_TIMESTAMP
                ORDER BY job.next_attempt_at, job.created_at, job.id
                LIMIT 1
                FOR UPDATE OF job SKIP LOCKED
                """, (row, index) -> new Job(row.getObject("id", UUID.class),
                row.getString("unit_reference"), row.getString("description")));
        if (jobs.isEmpty()) {
            return;
        }

        Job job = jobs.getFirst();
        String ticketReference;
        try {
            ticketReference = tickets.submit(job.id(), job.unitReference(), job.description());
        } catch (TicketGateway.Unavailable error) {
            database.update("""
                    UPDATE handoff_job SET next_attempt_at = CURRENT_TIMESTAMP + INTERVAL '30 seconds'
                    WHERE id = ?
                    """, job.id());
            log.warn("Ticket system unavailable for handoff {}. Retrying in 30 seconds.", job.id());
            return;
        }

        database.update("""
                UPDATE handoff_job SET ticket_reference = ?, delivered_at = CURRENT_TIMESTAMP
                WHERE id = ?
                """, ticketReference, job.id());
    }

    private record Job(UUID id, String unitReference, String description) {}
}
