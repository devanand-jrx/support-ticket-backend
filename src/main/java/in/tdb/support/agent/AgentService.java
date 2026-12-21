package in.tdb.support.agent;

import in.tdb.support.common.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AgentService {

    private final AgentRepository agents;

    public AgentService(AgentRepository agents) {
        this.agents = agents;
    }

    @Transactional
    public AgentResponse create(AgentRequest request) {
        Agent agent = new Agent(request.name().trim(), request.activeOrDefault(),
                request.maxActiveTicketsOr(Agent.DEFAULT_MAX_ACTIVE_TICKETS));
        return AgentResponse.from(agents.save(agent), 0);
    }

    @Transactional
    public AgentResponse update(Long id, AgentRequest request) {
        Agent agent = agents.lockById(id).orElseThrow(() -> ApiException.notFound("Agent", id));
        long inProgress = agents.countInProgressTickets(id);
        int maxActiveTickets = request.maxActiveTicketsOr(agent.getMaxActiveTickets());
        if (maxActiveTickets < inProgress) {
            throw ApiException.conflict("CAPACITY_BELOW_CURRENT_LOAD", "Agent " + id + " has " + inProgress
                    + " tickets in progress; maxActiveTickets cannot be lower than that");
        }
        agent.update(request.name().trim(), request.activeOrDefault(), maxActiveTickets);
        return AgentResponse.from(agent, inProgress);
    }

    @Transactional(readOnly = true)
    public AgentResponse get(Long id) {
        Agent agent = agents.findById(id).orElseThrow(() -> ApiException.notFound("Agent", id));
        return AgentResponse.from(agent, agents.countInProgressTickets(id));
    }
}
