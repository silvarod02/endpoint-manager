package br.senac.endpoint;

import jakarta.validation.constraints.*;
import java.time.*;

final class Dto {
    record Login(@NotBlank @Email @Size(max=160) String email,
                 @NotBlank @Size(max=72) String password) {
        @Override public String toString() { return "Login[credenciais omitidas]"; }
    }
    record Session(String token, String name, Role role) {
        @Override public String toString() { return "Session[credenciais omitidas]"; }
    }
    record EmployeeInput(@NotBlank @Size(max=120) String name,
                         @NotBlank @Email @Size(max=160) String email,
                         @NotBlank @Size(max=100) String department) {}
    record EmployeeView(Long id, String name, String email, String department) {}
    record AssetInput(@NotBlank @Size(max=40) String tag,
                      @NotBlank @Size(max=120) String name,
                      @NotBlank @Size(max=80) String category,
                      @NotNull AssetStatus status, @Positive Long employeeId) {}
    record AssetView(Long id, String tag, String name, String category,
                     AssetStatus status, Long employeeId, String employeeName) {}
    record TicketInput(@NotBlank @Size(max=150) String title,
                       @NotBlank @Size(max=2000) String description,
                       @NotNull Priority priority, @Positive Long assetId) {}
    record TicketUpdate(@NotNull TicketStatus status, @Size(max=2000) String resolution) {}
    record TicketView(Long id, String title, String description, Priority priority,
                      TicketStatus status, String requester, String asset,
                      String resolution, Instant createdAt, Instant closedAt) {}
    record MaintenanceInput(@NotNull @Positive Long assetId, @NotNull @PastOrPresent LocalDate performedOn,
                            @NotBlank @Size(max=2000) String description) {}
    record MaintenanceView(Long id, String asset, String technician, LocalDate performedOn, String description) {}
    record Dashboard(Long assets, Long available, Long employees, long activeTickets, Long maintenances) {}
}
