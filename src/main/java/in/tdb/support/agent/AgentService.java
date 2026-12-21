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
        return AgentResponse.from(agents.save(new Agent(request.name().trim(), request.activeOrDefault())));
    }

    @Transactional
    public AgentResponse update(Long id, AgentRequest request) {
        Agent agent = find(id);
        agent.update(request.name().trim(), request.activeOrDefault());
        return AgentResponse.from(agent);
    }

    @Transactional(readOnly = true)
    public AgentResponse get(Long id) {
        return AgentResponse.from(find(id));
    }

    private Agent find(Long id) {
        return agents.findById(id).orElseThrow(() -> ApiException.notFound("Agent", id));
    }
}
