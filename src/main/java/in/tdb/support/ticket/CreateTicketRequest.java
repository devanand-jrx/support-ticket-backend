package in.tdb.support.ticket;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTicketRequest(
        @NotBlank @Size(max = 100) String employeeName,
        @NotBlank @Email @Size(max = 254) String employeeEmail,
        @NotNull Long categoryId,
        @NotBlank @Size(max = 200) String subject,
        @NotBlank @Size(max = 5000) String description,
        @NotNull Priority priority) {

    public CreateTicketRequest {
        employeeEmail = EmployeeEmail.normalise(employeeEmail);
    }
}
