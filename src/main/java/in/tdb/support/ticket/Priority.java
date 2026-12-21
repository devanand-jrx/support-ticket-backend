package in.tdb.support.ticket;

import java.time.Duration;

public enum Priority {
    LOW(Duration.ofHours(24), 1),
    MEDIUM(Duration.ofHours(8), 2),
    HIGH(Duration.ofHours(2), 3);

    private final Duration resolutionTarget;
    private final int rank;

    Priority(Duration resolutionTarget, int rank) {
        this.resolutionTarget = resolutionTarget;
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }

    public Duration resolutionTarget() {
        return resolutionTarget;
    }
}
