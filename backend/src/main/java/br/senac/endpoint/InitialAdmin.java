package br.senac.endpoint;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(name = "app.demo", havingValue = "false", matchIfMissing = true)
class InitialAdmin implements ApplicationRunner {
    private final Accounts accounts;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    InitialAdmin(Accounts accounts, PasswordEncoder passwords,
                 @Value("${ADMIN_EMAIL:}") String email, @Value("${ADMIN_PASSWORD:}") String password) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override @Transactional
    public void run(ApplicationArguments args) {
        if (accounts.count() > 0 || email.isEmpty() && password.isEmpty()) return;
        if (email.length() > 160 || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")
            || password.isBlank() || password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Informe ADMIN_EMAIL e ADMIN_PASSWORD com e-mail válido e senha de 12 a 72 bytes.");
        }
        Account admin = new Account();
        admin.name = "Administrador";
        admin.email = email;
        admin.passwordHash = passwords.encode(password);
        admin.role = Role.ADMIN;
        accounts.save(admin);
    }
}
