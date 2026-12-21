package in.tdb.support.report;

import in.tdb.support.ticket.Priority;

public record PrioritySla(Priority priority, long resolved, long withinTarget, long late) {
}
