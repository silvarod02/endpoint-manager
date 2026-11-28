package br.senac.endpoint;

import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
class SupportService {
    private final Accounts accounts;
    private final Assets assets;
    private final Employees employees;
    private final Tickets tickets;
    private final Maintenances maintenances;
    private final InventoryService inventory;

    SupportService(Accounts accounts, Assets assets, Employees employees, Tickets tickets,
                   Maintenances maintenances, InventoryService inventory) {
        this.accounts = accounts;
        this.assets = assets;
        this.employees = employees;
        this.tickets = tickets;
        this.maintenances = maintenances;
        this.inventory = inventory;
    }

    @Transactional(readOnly = true)
    List<Dto.TicketView> tickets(Jwt principal) {
        List<Ticket> rows = requester(principal)
            ? tickets.findByRequesterIdOrderByIdDesc(accountId(principal))
            : tickets.findAllByOrderByIdDesc();
        return rows.stream().map(this::ticketView).toList();
    }

    Dto.TicketView open(Jwt principal, Dto.TicketInput input) {
        if (requester(principal) && input.assetId() != null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "A associação de ativos é restrita à equipe de TI.");
        }
        Ticket ticket = new Ticket();
        ticket.title = input.title().strip();
        ticket.description = input.description().strip();
        ticket.priority = input.priority();
        ticket.status = TicketStatus.ABERTO;
        ticket.requester = account(principal);
        ticket.asset = input.assetId() == null ? null : inventory.asset(input.assetId());
        ticket.createdAt = Instant.now();
        return ticketView(tickets.save(ticket));
    }

    Dto.TicketView update(Long id, Dto.TicketUpdate input) {
        Ticket ticket = tickets.findForUpdate(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Chamado não encontrado."));
        if (ticket.status == TicketStatus.ENCERRADO || input.status() == TicketStatus.ABERTO) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Transição de chamado inválida.");
        }
        if (input.status() == TicketStatus.ENCERRADO) {
            if (input.resolution() == null || input.resolution().isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a resolução para encerrar o chamado.");
            }
            ticket.resolution = input.resolution().strip();
            ticket.closedAt = Instant.now();
        }
        ticket.status = input.status();
        return ticketView(ticket);
    }

    @Transactional(readOnly = true)
    List<Dto.MaintenanceView> maintenances() {
        return maintenances.findAllByOrderByPerformedOnDescIdDesc().stream().map(this::maintenanceView).toList();
    }

    Dto.MaintenanceView record(Jwt principal, Dto.MaintenanceInput input) {
        Maintenance maintenance = new Maintenance();
        maintenance.asset = inventory.asset(input.assetId());
        maintenance.technician = account(principal);
        maintenance.performedOn = input.performedOn();
        maintenance.description = input.description().strip();
        return maintenanceView(maintenances.save(maintenance));
    }

    @Transactional(readOnly = true)
    Dto.Dashboard dashboard(Jwt principal) {
        if (requester(principal)) {
            return new Dto.Dashboard(null, null, null,
                tickets.countByRequesterIdAndStatusNot(accountId(principal), TicketStatus.ENCERRADO), null);
        }
        return new Dto.Dashboard(assets.count(), assets.countByStatus(AssetStatus.DISPONIVEL), employees.count(),
            tickets.countByStatusNot(TicketStatus.ENCERRADO), maintenances.count());
    }

    private boolean requester(Jwt principal) { return Role.SOLICITANTE.name().equals(principal.getClaimAsString("role")); }

    private Long accountId(Jwt principal) { return Long.valueOf(principal.getSubject()); }

    private Account account(Jwt principal) {
        return accounts.findById(accountId(principal))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Conta indisponível."));
    }

    private Dto.TicketView ticketView(Ticket ticket) {
        return new Dto.TicketView(ticket.id, ticket.title, ticket.description, ticket.priority, ticket.status,
            ticket.requester.name, ticket.asset == null ? null : ticket.asset.name,
            ticket.resolution, ticket.createdAt, ticket.closedAt);
    }

    private Dto.MaintenanceView maintenanceView(Maintenance maintenance) {
        return new Dto.MaintenanceView(maintenance.id, maintenance.asset.name, maintenance.technician.name,
            maintenance.performedOn, maintenance.description);
    }
}
