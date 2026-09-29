package com.goup.comandas.shared.config;

import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;
import com.goup.comandas.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
public class DevDataInitializer implements ApplicationRunner {

    private static final String TENANT_SLUG = "goup-local";

    private final TenantRepository tenantRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;

    public DevDataInitializer(
            TenantRepository tenantRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${DEV_ADMIN_EMAIL:admin@goup.local}") String adminEmail,
            @Value("${DEV_ADMIN_PASSWORD:admin123}") String adminPassword
    ) {
        this.tenantRepository = tenantRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = User.normalizeEmail(adminEmail);
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(ApplicationArguments args) {
        Tenant tenant = tenantRepository.findBySlug(TENANT_SLUG)
                .orElseGet(() -> tenantRepository.save(Tenant.create("GoUp Local", TENANT_SLUG)));

        if (!userRepository.existsByTenant_IdAndEmailIgnoreCase(tenant.getId(), adminEmail)) {
            userRepository.save(User.create(
                    tenant,
                    "Administrador",
                    adminEmail,
                    passwordEncoder.encode(adminPassword),
                    UserRole.ADMIN
            ));
        }
    }
}
