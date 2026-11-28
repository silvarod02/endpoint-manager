package br.senac.endpoint;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
class ApiController {
    private static final String STAFF = "hasAnyRole('ADMIN','TECNICO')";
    private static final String ADMIN = "hasRole('ADMIN')";
    private final AuthService auth;
    private final InventoryService inventory;
    private final SupportService support;

    ApiController(AuthService auth, InventoryService inventory, SupportService support) {
        this.auth = auth;
        this.inventory = inventory;
        this.support = support;
    }

    @PostMapping("/auth/login")
    public Dto.Session login(@Valid @RequestBody Dto.Login input) { return auth.login(input); }

    @GetMapping("/assets") @PreAuthorize(STAFF)
    public List<Dto.AssetView> assets() { return inventory.assets(); }

    @PostMapping("/assets") @PreAuthorize(STAFF) @ResponseStatus(HttpStatus.CREATED)
    public Dto.AssetView createAsset(@Valid @RequestBody Dto.AssetInput input) { return inventory.saveAsset(null, input); }

    @PutMapping("/assets/{id}") @PreAuthorize(STAFF)
    public Dto.AssetView updateAsset(@PathVariable Long id, @Valid @RequestBody Dto.AssetInput input) {
        return inventory.saveAsset(id, input);
    }

    @DeleteMapping("/assets/{id}") @PreAuthorize(ADMIN) @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAsset(@PathVariable Long id) { inventory.deleteAsset(id); }

    @GetMapping("/employees") @PreAuthorize(STAFF)
    public List<Dto.EmployeeView> employees() { return inventory.employees(); }

    @PostMapping("/employees") @PreAuthorize(ADMIN) @ResponseStatus(HttpStatus.CREATED)
    public Dto.EmployeeView createEmployee(@Valid @RequestBody Dto.EmployeeInput input) {
        return inventory.saveEmployee(null, input);
    }

    @PutMapping("/employees/{id}") @PreAuthorize(ADMIN)
    public Dto.EmployeeView updateEmployee(@PathVariable Long id, @Valid @RequestBody Dto.EmployeeInput input) {
        return inventory.saveEmployee(id, input);
    }

    @DeleteMapping("/employees/{id}") @PreAuthorize(ADMIN) @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteEmployee(@PathVariable Long id) { inventory.deleteEmployee(id); }

    @GetMapping("/tickets")
    public List<Dto.TicketView> tickets(@AuthenticationPrincipal Jwt principal) { return support.tickets(principal); }

    @PostMapping("/tickets") @ResponseStatus(HttpStatus.CREATED)
    public Dto.TicketView open(@AuthenticationPrincipal Jwt principal, @Valid @RequestBody Dto.TicketInput input) {
        return support.open(principal, input);
    }

    @PatchMapping("/tickets/{id}") @PreAuthorize(STAFF)
    public Dto.TicketView update(@PathVariable Long id, @Valid @RequestBody Dto.TicketUpdate input) {
        return support.update(id, input);
    }

    @GetMapping("/maintenances") @PreAuthorize(STAFF)
    public List<Dto.MaintenanceView> maintenances() { return support.maintenances(); }

    @PostMapping("/maintenances") @PreAuthorize(STAFF) @ResponseStatus(HttpStatus.CREATED)
    public Dto.MaintenanceView record(@AuthenticationPrincipal Jwt principal, @Valid @RequestBody Dto.MaintenanceInput input) {
        return support.record(principal, input);
    }

    @GetMapping("/dashboard")
    public Dto.Dashboard dashboard(@AuthenticationPrincipal Jwt principal) { return support.dashboard(principal); }
}
