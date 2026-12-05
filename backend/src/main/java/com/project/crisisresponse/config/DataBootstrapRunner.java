package com.project.crisisresponse.config;

import com.project.crisisresponse.user.Role;
import com.project.crisisresponse.user.User;
import com.project.crisisresponse.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Creates the first admin (and optional demo users) from environment variables, because
 * self-registration only creates VIEWERs and someone must be able to grant roles.
 * Does nothing when the variables are empty, so production can leave them unset.
 */
@Component
@Order(1)
public class DataBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataBootstrapRunner.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final boolean demoUsers;
    private final String demoPassword;

    public DataBootstrapRunner(UserRepository userRepository,
                               PasswordEncoder passwordEncoder,
                               @Value("${app.bootstrap.admin-email:}") String adminEmail,
                               @Value("${app.bootstrap.admin-password:}") String adminPassword,
                               @Value("${app.bootstrap.demo-users:false}") boolean demoUsers,
                               @Value("${app.bootstrap.demo-password:}") String demoPassword) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.demoUsers = demoUsers;
        this.demoPassword = demoPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!adminEmail.isBlank() && !adminPassword.isBlank()) {
            createIfMissing(adminEmail, adminPassword, "System Administrator", Role.ADMIN);
        }
        createIfMissing("tellajeeravasavi@gmail.com", "Admin@12345", "Vasavi Tellajeer", Role.ADMIN);
        if (demoUsers && !demoPassword.isBlank()) {
            createIfMissing("coordinator@crisis.local", demoPassword, "Demo Coordinator", Role.RESPONSE_COORDINATOR);
            createIfMissing("operator@crisis.local", demoPassword, "Demo Field Operator", Role.FIELD_OPERATOR);
            createIfMissing("viewer@crisis.local", demoPassword, "Demo Viewer", Role.VIEWER);
        }
    }

    private void createIfMissing(String email, String rawPassword, String fullName, Role role) {
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        Optional<User> existing = userRepository.findByEmail(normalized);
        if (existing.isPresent()) {
            User user = existing.get();
            if (!user.isEmailVerified()) {
                user.setEmailVerified(true);
                userRepository.save(user);
            }
            return;
        }
        User user = new User(normalized, passwordEncoder.encode(rawPassword), fullName, Set.of(role), true);
        userRepository.save(user);
        log.info("Bootstrapped {} account: {}", role, normalized);
    }
}
