package in.tdb.support.ticket;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService service;
    private final TicketAssignment assignment;
    private final TicketResolution resolution;

    public TicketController(TicketService service, TicketAssignment assignment, TicketResolution resolution) {
        this.service = service;
        this.assignment = assignment;
        this.resolution = resolution;
    }

    @PostMapping("/{id}/resolve")
    public TicketResponse resolve(@PathVariable Long id, @Valid @RequestBody ResolveTicketRequest request) {
        return resolution.resolve(id, request.resolutionNote());
    }

    @PostMapping("/{id}/assign")
    public TicketResponse assign(@PathVariable Long id, @Valid @RequestBody AssignTicketRequest request) {
        return assignment.assign(id, request.agentId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse create(@Valid @RequestBody CreateTicketRequest request) {
        return service.create(request);
    }

    @GetMapping
    public TicketPage search(@RequestParam(required = false) TicketStatus status,
                             @RequestParam(required = false) Priority priority,
                             @RequestParam(required = false) Long categoryId,
                             @RequestParam(required = false) Long assignedAgentId,
                             @RequestParam(required = false) String employeeEmail,
                             @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                             @RequestParam(required = false) String cursor) {
        String email = employeeEmail == null || employeeEmail.isBlank() ? null : EmployeeEmail.normalise(employeeEmail);
        return service.search(new TicketSearch(status, priority, categoryId, assignedAgentId, email, size,
                TicketCursor.decode(cursor)));
    }

    @GetMapping("/{id}")
    public TicketResponse get(@PathVariable Long id) {
        return service.get(id);
    }
}
