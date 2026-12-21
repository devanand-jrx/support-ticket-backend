package in.tdb.support.agent;

public record AgentResponse(Long id, String name, boolean active) {

    static AgentResponse from(Agent agent) {
        return new AgentResponse(agent.getId(), agent.getName(), agent.isActive());
    }
}
