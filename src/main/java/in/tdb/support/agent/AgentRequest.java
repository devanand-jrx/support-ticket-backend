package in.tdb.support.agent;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AgentRequest(@NotBlank @Size(max = 100) String name, Boolean active) {

    public boolean activeOrDefault() {
        return active == null || active;
    }
}
