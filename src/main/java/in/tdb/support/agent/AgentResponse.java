package in.tdb.support.agent;

public record AgentResponse(Long id, String name, boolean active, int maxActiveTickets, long activeTickets) {

    static AgentResponse from(Agent agent, long activeTickets) {
        return new AgentResponse(agent.getId(), agent.getName(), agent.isActive(), agent.getMaxActiveTickets(),
                activeTickets);
    }
}
