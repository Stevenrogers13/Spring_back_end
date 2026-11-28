package com.dailycodework.dreamshops.config;

import com.dailycodework.dreamshops.enums.Role;
import com.dailycodework.dreamshops.repository.UserRepository;
import com.dailycodework.dreamshops.request.CreateUserRequest;
import com.dailycodework.dreamshops.service.user.IUserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * Creates the first ADMIN account from environment variables, so no default credentials
 * are ever hard-coded or shipped in a database migration.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final AppProperties properties;
    private final UserRepository userRepository;
    private final IUserService userService;

    @Override
    public void run(ApplicationArguments args) {
        String email = properties.bootstrapAdmin().email();
        String password = properties.bootstrapAdmin().password();
        if (!StringUtils.hasText(email) || !StringUtils.hasText(password)) {
            return;
        }
        if (userRepository.existsByEmail(email.trim().toLowerCase(Locale.ROOT))) {
            return;
        }
        if (password.length() < 8) {
            log.warn("BOOTSTRAP_ADMIN_PASSWORD is shorter than 8 characters; admin account not created");
            return;
        }
        userService.createUser(new CreateUserRequest("Admin", "User", email, password), Role.ADMIN);
        log.info("Bootstrap admin account created for {}", email);
    }
}
