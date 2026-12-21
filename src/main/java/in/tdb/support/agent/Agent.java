package in.tdb.support.agent;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Agent {

    public static final int DEFAULT_MAX_ACTIVE_TICKETS = 5;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private boolean active;

    private int maxActiveTickets;

    protected Agent() {
    }

    public Agent(String name, boolean active, int maxActiveTickets) {
        this.name = name;
        this.active = active;
        this.maxActiveTickets = maxActiveTickets;
    }

    public void update(String name, boolean active, int maxActiveTickets) {
        this.name = name;
        this.active = active;
        this.maxActiveTickets = maxActiveTickets;
    }

    public boolean hasRoomFor(long inProgressTickets) {
        return inProgressTickets < maxActiveTickets;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }

    public int getMaxActiveTickets() {
        return maxActiveTickets;
    }
}
