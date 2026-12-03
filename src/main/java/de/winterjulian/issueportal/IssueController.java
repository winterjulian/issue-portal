package de.winterjulian.issueportal;

import java.net.URI;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class IssueController {
    private final IssueIntake intake;
    private final IssueProgress progress;

    IssueController(IssueIntake intake, IssueProgress progress) {
        this.intake = intake;
        this.progress = progress;
    }

    @PostMapping("/api/issues")
    ResponseEntity<Receipt> create(@Valid @RequestBody Submission submission) {
        UUID issueId = intake.receive(submission.unitReference(), submission.description());
        return ResponseEntity.created(URI.create("/api/issues/" + issueId))
                .body(new Receipt(issueId, "RECEIVED"));
    }

    @GetMapping("/api/issues/{issueId}")
    ResponseEntity<IssueProgress.Status> status(@PathVariable UUID issueId) {
        return progress.find(issueId)
                .map(status -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(status))
                .orElseGet(() -> ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build());
    }

    record Submission(
            @NotBlank @Size(max = 100) String unitReference,
            @NotBlank @Size(max = 4000) String description) {}

    record Receipt(UUID issueId, String status) {}
}
