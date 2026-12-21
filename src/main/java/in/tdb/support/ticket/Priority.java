package in.tdb.support.ticket;

import java.time.Duration;

public enum Priority {
    LOW(Duration.ofHours(24)),
    MEDIUM(Duration.ofHours(8)),
    HIGH(Duration.ofHours(2));

    private final Duration resolutionTarget;

    Priority(Duration resolutionTarget) {
        this.resolutionTarget = resolutionTarget;
    }

    public Duration resolutionTarget() {
        return resolutionTarget;
    }
}
