package de.winterjulian.issueportal;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class IssueIntakeTest {
    @Autowired
    private IssueIntake intake;

    @Autowired
    private JdbcTemplate database;

    @Test
    void commitsIssueAndHandoffTogether() {
        var issueId = intake.receive("DEMO-12", "Wasser unter der Spüle");

        assertThat(database.queryForObject("""
                SELECT issue.description FROM issue
                JOIN handoff_job ON handoff_job.issue_id = issue.id
                WHERE issue.id = ?
                """, String.class, issueId)).isEqualTo("Wasser unter der Spüle");
    }

    @Test
    void rollsBackIssueWhenHandoffInsertFails() {
        var description = "Rollback probe " + java.util.UUID.randomUUID();
        database.execute("""
                ALTER TABLE handoff_job
                ADD CONSTRAINT reject_new_handoffs CHECK (false) NOT VALID
                """);
        try {
            assertThatThrownBy(() -> intake.receive("DEMO-12", description))
                    .isInstanceOf(DataIntegrityViolationException.class);
            assertThat(database.queryForObject("""
                    SELECT count(*) FROM issue WHERE description = ?
                    """, Long.class, description)).isZero();
        } finally {
            database.execute("ALTER TABLE handoff_job DROP CONSTRAINT reject_new_handoffs");
        }
    }
}
