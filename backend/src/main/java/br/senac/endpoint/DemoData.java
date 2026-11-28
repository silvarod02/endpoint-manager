package br.senac.endpoint;

import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.demo", havingValue = "true")
class DemoData implements ApplicationRunner {
    private final Accounts accounts;
    private final PasswordEncoder passwords;
    private final InventoryService inventory;
    private final SupportService support;

    DemoData(Accounts accounts, PasswordEncoder passwords, InventoryService inventory, SupportService support) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.inventory = inventory;
        this.support = support;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (accounts.count() != 0) return;
        account("Marina Costa", "admin@demo.test", Role.ADMIN);
        Account technician = account("Rafael Lima", "tecnico@demo.test", Role.TECNICO);
        Account requester = account("Camila Rocha", "solicitante@demo.test", Role.SOLICITANTE);
        var employee = inventory.saveEmployee(null, new Dto.EmployeeInput("Camila Rocha", "camila@demo.test", "Financeiro"));
        inventory.saveEmployee(null, new Dto.EmployeeInput("Diego Alves", "diego@demo.test", "Operações"));
        var laptop = inventory.saveAsset(null, new Dto.AssetInput("EQ-001", "Notebook Latitude 5440", "Notebook", AssetStatus.EM_USO, employee.id()));
        inventory.saveAsset(null, new Dto.AssetInput("EQ-002", "Monitor UltraSharp 24", "Monitor", AssetStatus.DISPONIVEL, null));
        inventory.saveAsset(null, new Dto.AssetInput("EQ-003", "Impressora LaserJet", "Impressora", AssetStatus.MANUTENCAO, null));
        support.open(principal(requester), new Dto.TicketInput("Acesso à pasta do Financeiro",
            "A pasta compartilhada está exibindo acesso negado.", Priority.ALTA, null));
        var ticket = support.open(principal(technician), new Dto.TicketInput("Atualização do notebook",
            "Preparar atualização de rotina.", Priority.MEDIA, laptop.id()));
        support.update(ticket.id(), new Dto.TicketUpdate(TicketStatus.EM_ATENDIMENTO, null));
        support.record(principal(technician), new Dto.MaintenanceInput(laptop.id(), LocalDate.now().minusDays(5),
            "Verificação de bateria e atualização de firmware."));
    }

    private Account account(String name, String email, Role role) {
        Account account = new Account();
        account.name = name;
        account.email = email;
        account.role = role;
        account.passwordHash = passwords.encode("EndpointDemo2026!");
        return accounts.save(account);
    }

    private org.springframework.security.oauth2.jwt.Jwt principal(Account account) {
        return org.springframework.security.oauth2.jwt.Jwt.withTokenValue("demo-seed").header("alg", "none")
            .subject(account.id.toString()).claim("role", account.role.name()).build();
    }
}
