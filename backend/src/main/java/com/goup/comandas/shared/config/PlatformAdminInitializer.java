package com.goup.comandas.shared.config;

import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.tenant.service.PlatformTenantService;
import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;
import com.goup.comandas.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PlatformAdminInitializer implements ApplicationRunner {
    private final TenantRepository tenants;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;

    public PlatformAdminInitializer(TenantRepository tenants, UserRepository users, PasswordEncoder passwords,
                                    @Value("${PLATFORM_ADMIN_EMAIL:}") String email,
                                    @Value("${PLATFORM_ADMIN_PASSWORD:}") String password) {
        this.tenants = tenants;
        this.users = users;
        this.passwords = passwords;
        this.email = email.trim();
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() && password.isBlank()) return;
        if (email.isBlank() || !email.contains("@") || password.length() < 12) {
            throw new IllegalStateException("Configure PLATFORM_ADMIN_EMAIL e PLATFORM_ADMIN_PASSWORD (mínimo de 12 caracteres) para criar o acesso da plataforma.");
        }
        Tenant platform = tenants.findBySlug(PlatformTenantService.PLATFORM_SLUG)
                .orElseGet(() -> tenants.save(Tenant.create("GoUp Plataforma", PlatformTenantService.PLATFORM_SLUG)));
        if (users.findFirstByTenant_IdAndRoleOrderByCreatedAtAsc(platform.getId(), UserRole.SUPER_ADMIN).isPresent()) return;
        if (users.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException("PLATFORM_ADMIN_EMAIL já pertence a outra conta.");
        }
        users.save(User.create(platform, "Super Admin GoUp", email, passwords.encode(password), UserRole.SUPER_ADMIN));
    }
}
