package com.wtn.bank.auth;

import com.wtn.bank.common.ApiException;
import com.wtn.bank.common.CustomerRegisteredEvent;
import com.wtn.bank.common.EventJson;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

@RestController
@RequestMapping("/auth")
public class AuthController {

    public record RegisterRequest(
            @NotBlank @Pattern(regexp = "[A-Za-z0-9_.]{3,30}", message = "3-30 letters, digits, dot or underscore") String username,
            @NotBlank @Size(min = 8, max = 60, message = "must be 8-60 characters") String password,
            @NotBlank @Size(max = 100) String fullName,
            @NotBlank @Email @Size(max = 100) String email,
            @NotBlank @Pattern(regexp = "\\d{10}", message = "must be 10 digits") String phone) { }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) { }

    public record TokenResponse(String token, String username, String role, Long userId, long expiresInSeconds) { }

    private static final Logger log = LoggerFactory.getLogger(AuthController.class);
    private static final long EXPIRY_SECONDS = 3600;

    private final AppUserRepository users;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final KafkaTemplate<String, String> kafka;

    public AuthController(AppUserRepository users, PasswordEncoder passwords, JwtEncoder jwt,
                          KafkaTemplate<String, String> kafka) {
        this.users = users;
        this.passwords = passwords;
        this.jwt = jwt;
        this.kafka = kafka;
    }

    /** Public sign-up. The role is always CUSTOMER: nobody can register themselves as admin. */
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public TokenResponse register(@Valid @RequestBody RegisterRequest request) {
        String username = request.username().toLowerCase();
        if (users.existsByUsername(username)) {
            throw ApiException.conflict("Username is already taken");
        }
        AppUser user = users.save(new AppUser(username, passwords.encode(request.password()), "CUSTOMER"));
        try {
            kafka.send(CustomerRegisteredEvent.TOPIC, String.valueOf(user.getId()), EventJson.write(
                    new CustomerRegisteredEvent(user.getId(), request.fullName(), request.email(), request.phone())));
        } catch (RuntimeException e) {
            log.error("Could not publish registration of user {}", user.getId(), e);
        }
        return token(user);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        AppUser user = users.findByUsername(request.username().toLowerCase())
                .filter(u -> passwords.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong username or password"));
        return token(user);
    }

    private TokenResponse token(AppUser user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(EXPIRY_SECONDS))
                .claim("role", user.getRole())
                .claim("userId", user.getId())
                .build();
        String value = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
        return new TokenResponse(value, user.getUsername(), user.getRole(), user.getId(), EXPIRY_SECONDS);
    }
}
