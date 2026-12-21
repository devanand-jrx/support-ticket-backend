package in.tdb.support.ticket;

import java.time.Instant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Ticket t set t.status = :inProgress, t.assignedAgentId = :agentId "
            + "where t.id = :ticketId and t.status = :open")
    int assignIfOpen(Long ticketId, Long agentId, TicketStatus open, TicketStatus inProgress);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Ticket t set t.status = :resolved, t.resolvedAt = :resolvedAt, t.resolutionNote = :note "
            + "where t.id = :ticketId and t.status = :inProgress")
    int resolveIfInProgress(Long ticketId, String note, Instant resolvedAt, TicketStatus inProgress,
                            TicketStatus resolved);
}
