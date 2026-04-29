package com.fraudengine.config;

import com.fraudengine.security.AdminUser;
import com.fraudengine.security.AdminUserRepository;
import com.fraudengine.security.Role;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.security.seed-admin-username}")
    private String adminUsername;

    @Value("${app.security.seed-admin-password}")
    private String adminPassword;

    @Value("${app.security.seed-analyst-username}")
    private String analystUsername;

    @Value("${app.security.seed-analyst-password}")
    private String analystPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedUser(adminUsername, adminPassword, Role.ADMIN);
        seedUser(analystUsername, analystPassword, Role.ANALYST);
    }

    private void seedUser(String username, String password, Role role) {
        if (adminUserRepository.existsByUsername(username)) {
            return;
        }
        AdminUser user = new AdminUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setEnabled(true);
        adminUserRepository.save(user);
        log.info("Seeded {} user: {}", role, username);
    }
}
