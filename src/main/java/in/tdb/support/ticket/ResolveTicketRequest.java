package in.tdb.support.ticket;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResolveTicketRequest(@NotBlank @Size(max = 2000) String resolutionNote) {

    public ResolveTicketRequest {
        resolutionNote = resolutionNote == null ? null : resolutionNote.trim();
    }
}
