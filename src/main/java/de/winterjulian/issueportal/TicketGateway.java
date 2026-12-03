package de.winterjulian.issueportal;

import java.util.UUID;

interface TicketGateway {
    // Repeated submissions with the same job ID must return the same reference.
    String submit(UUID jobId, String unitReference, String description);

    class Unavailable extends RuntimeException {
        Unavailable(String message) {
            super(message);
        }
    }
}
