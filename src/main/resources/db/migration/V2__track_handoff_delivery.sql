ALTER TABLE handoff_job
    ADD COLUMN next_attempt_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN ticket_reference VARCHAR(100),
    ADD COLUMN delivered_at TIMESTAMPTZ,
    ADD CONSTRAINT handoff_delivery_complete
        CHECK ((ticket_reference IS NULL) = (delivered_at IS NULL));

CREATE INDEX handoff_job_pending_idx
    ON handoff_job (next_attempt_at, created_at, id)
    WHERE delivered_at IS NULL;
