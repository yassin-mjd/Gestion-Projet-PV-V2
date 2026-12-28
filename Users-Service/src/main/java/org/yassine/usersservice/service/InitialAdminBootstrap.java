package org.yassine.usersservice.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.yassine.usersservice.entities.User;
import org.yassine.usersservice.enums.Role;
import org.yassine.usersservice.repository.UserRepository;

import java.util.Locale;

@Component
public class InitialAdminBootstrap implements ApplicationRunner {

    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String name;
    private final String email;
    private final String password;

    public InitialAdminBootstrap(
            UserRepository repository,
            PasswordEncoder passwordEncoder,
            @Value("${security.bootstrap-admin.name:}") String name,
            @Value("${security.bootstrap-admin.email:}") String email,
            @Value("${security.bootstrap-admin.password:}") String password
    ) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        boolean nameSet = !name.isBlank();
        boolean emailSet = !email.isBlank();
        boolean passwordSet = !password.isBlank();
        if (!nameSet && !emailSet && !passwordSet) {
            return;
        }
        if (!nameSet || !emailSet || !passwordSet || password.length() < 12 || password.length() > 72) {
            throw new IllegalStateException(
                    "Set a bootstrap administrator name, email, and a password between 12 and 72 characters."
            );
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        var existingUser = repository.findByEmailIgnoreCase(normalizedEmail);
        if (existingUser.isPresent()) {
            if (existingUser.get().getRole() == Role.ADMIN && existingUser.get().isActive()) {
                return;
            }
            throw new IllegalStateException(
                    "The bootstrap administrator email already belongs to a non-active administrator account."
            );
        }

        User admin = new User();
        admin.setName(name.trim());
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        repository.save(admin);
    }
}
