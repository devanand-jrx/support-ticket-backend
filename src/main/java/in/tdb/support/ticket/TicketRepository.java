package in.tdb.support.ticket;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Ticket t set t.status = :inProgress, t.assignedAgentId = :agentId "
            + "where t.id = :ticketId and t.status = :open")
    int assignIfOpen(Long ticketId, Long agentId, TicketStatus open, TicketStatus inProgress);
}
