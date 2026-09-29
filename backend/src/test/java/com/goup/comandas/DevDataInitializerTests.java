package com.goup.comandas;

import com.goup.comandas.shared.config.DevDataInitializer;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevDataInitializerTests {

    @Mock
    private TenantRepository tenantRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void createsTenantAndAdminWhenDevelopmentDatabaseIsEmpty() throws Exception {
        when(tenantRepository.findBySlug("goup-local")).thenReturn(Optional.empty());
        when(tenantRepository.save(any(Tenant.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.existsByTenant_IdAndEmailIgnoreCase(null, "admin@goup.local")).thenReturn(false);
        when(passwordEncoder.encode("admin123")).thenReturn("encoded-password");

        initializer().run(new DefaultApplicationArguments());

        ArgumentCaptor<Tenant> tenantCaptor = ArgumentCaptor.forClass(Tenant.class);
        verify(tenantRepository).save(tenantCaptor.capture());
        assertThat(tenantCaptor.getValue().getSlug()).isEqualTo("goup-local");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getEmail()).isEqualTo("admin@goup.local");
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("encoded-password");
        assertThat(userCaptor.getValue().getRole()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void doesNotDuplicateExistingAdmin() throws Exception {
        Tenant tenant = Tenant.create("GoUp Local", "goup-local");
        when(tenantRepository.findBySlug("goup-local")).thenReturn(Optional.of(tenant));
        when(userRepository.existsByTenant_IdAndEmailIgnoreCase(null, "admin@goup.local")).thenReturn(true);

        initializer().run(new DefaultApplicationArguments());

        verify(userRepository, never()).save(any(User.class));
        verify(passwordEncoder, never()).encode(any());
    }

    private DevDataInitializer initializer() {
        return new DevDataInitializer(
                tenantRepository,
                userRepository,
                passwordEncoder,
                "admin@goup.local",
                "admin123"
        );
    }
}
