package br.senac.endpoint;

import java.time.Instant;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
class AuthService {
    private final Accounts accounts;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final String dummyHash;

    AuthService(Accounts accounts, PasswordEncoder passwords, JwtEncoder encoder) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.encoder = encoder;
        this.dummyHash = passwords.encode(java.util.UUID.randomUUID().toString());
    }

    Dto.Session login(Dto.Login input) {
        Account account = accounts.findByEmail(input.email().strip().toLowerCase(Locale.ROOT)).orElse(null);
        boolean valid = input.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72
            && passwords.matches(input.password(), account == null ? dummyHash : account.passwordHash);
        if (!valid || account == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "E-mail ou senha inválidos.");
        }
        Instant now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(SecurityConfig.ISSUER).subject(account.id.toString())
            .issuedAt(now).expiresAt(now.plusSeconds(3600)).claim("role", account.role.name()).build();
        String token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
            .getTokenValue();
        return new Dto.Session(token, account.name, account.role);
    }
}
