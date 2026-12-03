package de.winterjulian.issueportal;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class IssueIntake {
    private final JdbcTemplate database;

    IssueIntake(JdbcTemplate database) {
        this.database = database;
    }

    @Transactional
    public UUID receive(String unitReference, String description) {
        UUID issueId = UUID.randomUUID();

        database.update("""
                INSERT INTO issue (id, unit_reference, description)
                VALUES (?, ?, ?)
                """, issueId, unitReference.strip(), description.strip());

        database.update("""
                INSERT INTO handoff_job (id, issue_id)
                VALUES (?, ?)
                """, UUID.randomUUID(), issueId);

        return issueId;
    }
}
