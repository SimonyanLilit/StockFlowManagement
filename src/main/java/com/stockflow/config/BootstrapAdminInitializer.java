package com.stockflow.config;

import com.stockflow.domain.enums.RoleName;
import com.stockflow.entity.Role;
import com.stockflow.entity.User;
import com.stockflow.repository.RoleRepository;
import com.stockflow.repository.UserRepository;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Configures bootstrap admin initializer application behavior.
 */
@Component
public class BootstrapAdminInitializer implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminInitializer.class);

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String firstName;
    private final String lastName;

    public BootstrapAdminInitializer(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            @Value("${stockflow.bootstrap.admin.email}") String email,
            @Value("${stockflow.bootstrap.admin.password}") String password,
            @Value("${stockflow.bootstrap.admin.first-name}") String firstName,
            @Value("${stockflow.bootstrap.admin.last-name}") String lastName) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
        this.firstName = firstName;
        this.lastName = lastName;
    }

    /**
     * Creates the configured bootstrap administrator when it does not already exist.
     *
     * @param args command-line arguments supplied to the application
     */
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.debug("Bootstrap administrator already exists");
            return;
        }
        if (password.length() < 12) {
            throw new IllegalStateException(
                    "Bootstrap administrator password must contain at least 12 characters");
        }
        Role adminRole =
                roleRepository
                        .findByName(RoleName.ADMIN)
                        .orElseThrow(() -> new IllegalStateException("ADMIN role was not created by Flyway"));
        User admin =
                new User(
                        firstName.trim(), lastName.trim(), normalizedEmail, passwordEncoder.encode(password));
        admin.getRoles().add(adminRole);
        userRepository.save(admin);
        log.info("Bootstrap administrator created userId={}", admin.getId());
    }
}
