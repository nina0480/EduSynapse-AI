package com.edusynapse.service;

import com.edusynapse.dto.AuthDto;
import com.edusynapse.entity.User;
import com.edusynapse.exception.ResourceNotFoundException;
import com.edusynapse.repository.UserRepository;
import com.edusynapse.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    // Hash of a random value; used so unknown emails cost the same time as wrong passwords.
    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private final String dummyHash;
    private final boolean openLogin;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt,
                       @Value("${edusynapse.demo.open-login:false}") boolean openLogin) {
        this.openLogin = openLogin;
        if (openLogin) log.warn("*** DEMO OPEN LOGIN IS ON: any username/password signs in as the first ADMIN. Never use this outside local demos. ***");
        this.users = users; this.encoder = encoder; this.jwt = jwt;
        this.dummyHash = encoder.encode(java.util.UUID.randomUUID().toString());
    }

    public AuthDto.AuthConfig config() { return new AuthDto.AuthConfig(openLogin); }

    @Transactional(readOnly = true)
    public AuthDto.LoginResponse login(AuthDto.LoginRequest req) {
        if (openLogin) {
            User admin = users.findFirstByRoleAndActiveTrueOrderByIdAsc(com.edusynapse.entity.Role.ADMIN)
                    .orElseThrow(() -> new BadCredentialsException("No admin user exists yet; start the backend once to seed users"));
            return new AuthDto.LoginResponse(jwt.generate(admin), jwt.getExpirationMinutes(), toInfo(admin));
        }
        String email = req.email() == null ? "" : req.email().trim();
        String password = req.password() == null ? "" : req.password();
        if (email.isEmpty() || password.isEmpty()) throw new BadCredentialsException("Invalid credentials");
        User u = users.findByEmailIgnoreCase(email).orElse(null);
        boolean ok = encoder.matches(password, u != null ? u.getPasswordHash() : dummyHash);
        if (u == null || !ok || !u.isActive()) throw new BadCredentialsException("Invalid credentials");
        return new AuthDto.LoginResponse(jwt.generate(u), jwt.getExpirationMinutes(), toInfo(u));
    }

    @Transactional(readOnly = true)
    public AuthDto.UserInfo me(String email) {
        return toInfo(users.findByEmailIgnoreCase(email).orElseThrow(() -> new ResourceNotFoundException("User not found")));
    }

    private AuthDto.UserInfo toInfo(User u) {
        return new AuthDto.UserInfo(u.getId(), u.getName(), u.getEmail(), u.getRole().name(),
                u.getBranch() == null ? null : u.getBranch().getId(),
                u.getBranch() == null ? null : u.getBranch().getName());
    }
}
