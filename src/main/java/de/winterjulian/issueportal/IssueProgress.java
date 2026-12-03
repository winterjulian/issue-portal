package de.winterjulian.issueportal;

import java.util.Optional;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
class IssueProgress {
    private final JdbcTemplate database;

    IssueProgress(JdbcTemplate database) {
        this.database = database;
    }

    Optional<Status> find(UUID issueId) {
        return database.query("""
                SELECT ticket_reference FROM handoff_job WHERE issue_id = ?
                """, (row, index) -> {
            String ticketReference = row.getString("ticket_reference");
            return new Status(issueId, ticketReference == null ? "RECEIVED" : "DELIVERED", ticketReference);
        }, issueId).stream().findFirst();
    }

    record Status(UUID issueId, String status, String ticketReference) {}
}
