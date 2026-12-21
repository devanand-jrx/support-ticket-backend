package in.tdb.support.ticket;

import in.tdb.support.agent.Agent;
import in.tdb.support.agent.AgentRepository;
import in.tdb.support.common.ApiException;
import java.time.ZoneId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TicketAssignment {

    private final TicketRepository tickets;
    private final AgentRepository agents;
    private final ZoneId businessZone;

    public TicketAssignment(TicketRepository tickets, AgentRepository agents, ZoneId businessZone) {
        this.tickets = tickets;
        this.agents = agents;
        this.businessZone = businessZone;
    }

    @Transactional
    public TicketResponse assign(Long ticketId, Long agentId) {
        Agent agent = lockActiveAgent(agentId);
        Ticket ticket = tickets.findById(ticketId).orElseThrow(() -> ApiException.notFound("Ticket", ticketId));
        if (ticket.isInProgressWith(agentId)) {
            return TicketResponse.from(ticket, businessZone);
        }
        long inProgress = agents.countInProgressTickets(agentId);
        if (!agent.hasRoomFor(inProgress)) {
            throw ApiException.conflict("AGENT_AT_CAPACITY", "Agent " + agentId + " already has " + inProgress
                    + " of " + agent.getMaxActiveTickets() + " tickets in progress");
        }
        if (tickets.assignIfOpen(ticketId, agentId, TicketStatus.OPEN, TicketStatus.IN_PROGRESS) == 0) {
            throw ApiException.conflict("TICKET_ALREADY_ASSIGNED",
                    "Ticket " + ticketId + " is no longer open for assignment");
        }
        return TicketResponse.from(tickets.findById(ticketId).orElseThrow(), businessZone);
    }

    private Agent lockActiveAgent(Long agentId) {
        Agent agent = agents.lockById(agentId).orElseThrow(() -> ApiException.unprocessable("AGENT_NOT_FOUND",
                "Agent " + agentId + " does not exist"));
        if (!agent.isActive()) {
            throw ApiException.unprocessable("AGENT_INACTIVE",
                    "Agent " + agentId + " is inactive and cannot take tickets");
        }
        return agent;
    }
}
