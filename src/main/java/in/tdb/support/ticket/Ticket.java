package in.tdb.support.ticket;

import in.tdb.support.category.Category;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Entity
public class Ticket {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String employeeName;

    private String employeeEmail;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    private String subject;

    private String description;

    @Enumerated(EnumType.STRING)
    private Priority priority;

    @Column(name = "priority_rank")
    private int priorityRank;

    @Column(name = "assigned_agent_id")
    private Long assignedAgentId;

    @Enumerated(EnumType.STRING)
    private TicketStatus status;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "resolution_due_at")
    private Instant resolutionDueAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    private String resolutionNote;

    protected Ticket() {
    }

    public Ticket(String employeeName, String employeeEmail, Category category, String subject,
                  String description, Priority priority, Instant now) {
        this.employeeName = employeeName;
        this.employeeEmail = employeeEmail;
        this.category = category;
        this.subject = subject;
        this.description = description;
        this.priority = priority;
        this.priorityRank = priority.rank();
        this.status = TicketStatus.OPEN;
        this.createdAt = now.truncatedTo(ChronoUnit.MICROS);
        this.resolutionDueAt = createdAt.plus(priority.resolutionTarget());
    }

    public boolean isInProgressWith(Long agentId) {
        return status == TicketStatus.IN_PROGRESS && agentId.equals(assignedAgentId);
    }

    public Long getId() {
        return id;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public String getEmployeeEmail() {
        return employeeEmail;
    }

    public Category getCategory() {
        return category;
    }

    public String getSubject() {
        return subject;
    }

    public String getDescription() {
        return description;
    }

    public Priority getPriority() {
        return priority;
    }

    public int getPriorityRank() {
        return priorityRank;
    }

    public Long getAssignedAgentId() {
        return assignedAgentId;
    }

    public TicketStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getResolutionDueAt() {
        return resolutionDueAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }
}
