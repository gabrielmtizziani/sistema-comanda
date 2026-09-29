package com.goup.comandas;

import com.goup.comandas.shared.config.PlatformAdminInitializer;
import com.goup.comandas.tenant.entity.Tenant;
import com.goup.comandas.tenant.repository.TenantRepository;
import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.entity.UserRole;
import com.goup.comandas.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.Optional;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlatformAdminInitializerTests {
    @Mock TenantRepository tenants;
    @Mock UserRepository users;
    @Mock PasswordEncoder passwords;

    @Test
    void createsFirstSuperAdminOnlyWithExplicitCredentials() throws Exception {
        when(tenants.findBySlug("goup-platform")).thenReturn(Optional.empty());
        when(tenants.save(any(Tenant.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(passwords.encode("senhaMuitoForte123")).thenReturn("encoded");

        initializer("dono@goup.local", "senhaMuitoForte123").run(new DefaultApplicationArguments());

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getRole()).isEqualTo(UserRole.SUPER_ADMIN);
        assertThat(saved.getValue().getTenant().getSlug()).isEqualTo("goup-platform");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("encoded");
    }

    @Test
    void noCredentialsDoesNotCreateAnyAccount() throws Exception {
        initializer("", "").run(new DefaultApplicationArguments());
        verifyNoInteractions(tenants, users, passwords);
    }

    @Test
    void rejectsIncompleteBootstrapConfiguration() {
        assertThatThrownBy(() -> initializer("dono@goup.local", "curta").run(new DefaultApplicationArguments()))
                .isInstanceOf(IllegalStateException.class);
        verifyNoInteractions(tenants, users, passwords);
    }

    private PlatformAdminInitializer initializer(String email, String password) {
        return new PlatformAdminInitializer(tenants, users, passwords, email, password);
    }
}
