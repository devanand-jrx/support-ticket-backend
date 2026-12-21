package in.tdb.support.agent;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AgentRepository extends JpaRepository<Agent, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Agent a where a.id = :id")
    Optional<Agent> lockById(Long id);

    @Query(value = "select count(*) from ticket where assigned_agent_id = :agentId and status = 'IN_PROGRESS'",
            nativeQuery = true)
    long countInProgressTickets(Long agentId);
}
