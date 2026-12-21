package in.tdb.support.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryRequest(@NotBlank @Size(max = 100) String name, Boolean active) {

    public boolean activeOrDefault() {
        return active == null || active;
    }
}
