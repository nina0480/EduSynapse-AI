package com.edusynapse.config;

import com.edusynapse.entity.Branch;
import com.edusynapse.entity.Role;
import com.edusynapse.entity.User;
import com.edusynapse.repository.BranchRepository;
import com.edusynapse.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Ensures the three demo accounts exist at every startup (admin, manager, faculty).
 * All three use the password from edusynapse.seed.password (default "demo123"), stored BCrypt-hashed.
 * If an account already exists, its password/role are re-synced to the configured value.
 * DEMO/DEVELOPMENT behaviour: remove or change before any real deployment.
 */
@Component
public class UserSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(UserSeeder.class);
    private final UserRepository users;
    private final BranchRepository branches;
    private final PasswordEncoder encoder;
    private final String configured;

    public UserSeeder(UserRepository users, BranchRepository branches, PasswordEncoder encoder,
                      @Value("${edusynapse.seed.password:}") String configured) {
        this.users = users; this.branches = branches; this.encoder = encoder; this.configured = configured;
    }

    @Override
    public void run(String... args) {
        boolean generated = configured == null || configured.isBlank();
        String password = configured;
        if (generated) {
            byte[] b = new byte[12];
            new SecureRandom().nextBytes(b);
            password = Base64.getUrlEncoder().withoutPadding().encodeToString(b);
        }
        Branch first = branches.findAll().stream().findFirst().orElse(null);
        upsert("Platform Admin", "admin@edusynapse.ai", Role.ADMIN, null, password, !generated);
        upsert("Branch Manager", "manager@edusynapse.ai", Role.BRANCH_MANAGER, first, password, !generated);
        upsert("Faculty User", "faculty@edusynapse.ai", Role.FACULTY, first, password, !generated);
        log.warn("Demo accounts ready: admin@edusynapse.ai, manager@edusynapse.ai, faculty@edusynapse.ai");
        if (generated) log.warn("Generated demo password (shown once): {}", password);
    }

    private void upsert(String name, String email, Role role, Branch branch, String password, boolean sync) {
        User u = users.findByEmailIgnoreCase(email).orElse(null);
        if (u == null) {
            u = new User();
            u.setName(name); u.setEmail(email); u.setRole(role); u.setBranch(branch);
            u.setPasswordHash(encoder.encode(password));
            users.save(u);
            return;
        }
        if (!sync) return;
        boolean changed = false;
        if (!encoder.matches(password, u.getPasswordHash())) { u.setPasswordHash(encoder.encode(password)); changed = true; }
        if (u.getRole() != role) { u.setRole(role); changed = true; }
        if (!u.isActive()) { u.setActive(true); changed = true; }
        if (u.getBranch() == null && branch != null && role != Role.ADMIN) { u.setBranch(branch); changed = true; }
        if (changed) users.save(u);
    }
}
