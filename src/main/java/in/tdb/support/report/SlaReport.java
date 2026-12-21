package in.tdb.support.report;

import java.time.LocalDate;
import java.util.List;

public record SlaReport(LocalDate date, List<PrioritySla> byPriority, long totalResolved, long totalWithinTarget,
                        long totalLate, Long averageResolutionMinutes) {
}
