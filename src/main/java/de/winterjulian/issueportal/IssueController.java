package de.winterjulian.issueportal;

import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
class IssueController {
    private final IssueIntake intake;

    IssueController(IssueIntake intake) {
        this.intake = intake;
    }

    @PostMapping("/api/issues")
    @ResponseStatus(HttpStatus.CREATED)
    Receipt create(@Valid @RequestBody Submission submission) {
        UUID issueId = intake.receive(submission.unitReference(), submission.description());
        return new Receipt(issueId, "RECEIVED");
    }

    record Submission(
            @NotBlank @Size(max = 100) String unitReference,
            @NotBlank @Size(max = 4000) String description) {}

    record Receipt(UUID issueId, String status) {}
}
