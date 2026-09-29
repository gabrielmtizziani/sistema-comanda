package com.goup.comandas.auth.security;

import com.goup.comandas.user.entity.UserRole;
import com.goup.comandas.user.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenService tokenService;
    private final UserRepository userRepository;

    public JwtAuthenticationFilter(JwtTokenService tokenService, UserRepository userRepository) {
        this.tokenService = tokenService;
        this.userRepository = userRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            Jwt jwt = tokenService.decode(authorization.substring(BEARER_PREFIX.length()));
            if (!"ACCESS".equals(jwt.getClaimAsString("type"))) {
                filterChain.doFilter(request, response);
                return;
            }

            UUID userId = UUID.fromString(jwt.getSubject());
            UUID tenantId = UUID.fromString(jwt.getClaimAsString("tenant"));
            var current = userRepository.findByIdAndTenant_Id(userId, tenantId)
                    .filter(found -> found.isActive() && found.getTenant().isActive());
            Object versionClaim = jwt.getClaim("sessionVersion");
            long tokenVersion = versionClaim instanceof Number version ? version.longValue() : 0;
            if (current.isEmpty() || current.get().getSessionVersion() != tokenVersion) {
                filterChain.doFilter(request, response);
                return;
            }
            UserRole role = current.get().getRole();
            AuthenticatedUser principal = new AuthenticatedUser(
                    userId,
                    tenantId,
                    current.get().getEmail(),
                    role
            );
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    principal,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
        } catch (JwtException | IllegalArgumentException ignored) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
