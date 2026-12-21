package in.tdb.support.agent;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentRequest(@NotBlank @Size(max = 100) String name, Boolean active,
                           @Min(1) @Max(50) Integer maxActiveTickets) {

    public boolean activeOrDefault() {
        return active == null || active;
    }

    public int maxActiveTicketsOr(int fallback) {
        return maxActiveTickets == null ? fallback : maxActiveTickets;
    }
}
