package com.goup.comandas.auth.service;

import com.goup.comandas.auth.config.AuthProperties;
import com.goup.comandas.auth.config.JwtProperties;
import com.goup.comandas.auth.dto.LoginRequest;
import com.goup.comandas.auth.dto.LoginResponse;
import com.goup.comandas.auth.dto.UserResponse;
import com.goup.comandas.auth.entity.RefreshToken;
import com.goup.comandas.auth.repository.RefreshTokenRepository;
import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.auth.security.JwtTokenService;
import com.goup.comandas.shared.exception.BusinessException;
import com.goup.comandas.user.entity.User;
import com.goup.comandas.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
public class AuthService {

    private static final String DUMMY_PASSWORD_HASH =
            "$2a$12$4eY4SWyY3xw6f0QGEQGfKeOeJDuTLP1h5QdFvQV.wQQUFL6s7dM8y";

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokenService;
    private final RefreshTokenCodec refreshTokenCodec;
    private final LoginRateLimiter rateLimiter;
    private final AuthProperties authProperties;
    private final JwtProperties jwtProperties;
    private final Clock clock;

    public AuthService(
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService tokenService,
            RefreshTokenCodec refreshTokenCodec,
            LoginRateLimiter rateLimiter,
            AuthProperties authProperties,
            JwtProperties jwtProperties,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.refreshTokenCodec = refreshTokenCodec;
        this.rateLimiter = rateLimiter;
        this.authProperties = authProperties;
        this.jwtProperties = jwtProperties;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public AuthResult login(LoginRequest request, String ipAddress, String userAgent) {
        rateLimiter.check("auth:source:" + ipAddress, authProperties.sourceRateLimitRequests());
        String normalizedEmail = User.normalizeEmail(request.email());
        rateLimiter.check("login:account:" + normalizedEmail + ":" + ipAddress);
        Instant now = clock.instant();
        List<User> matches = userRepository.findAllByEmailIgnoreCase(normalizedEmail);

        if (matches.size() != 1) {
            passwordEncoder.matches(request.password(), DUMMY_PASSWORD_HASH);
            throw invalidCredentials();
        }

        User user = matches.getFirst();
        if (!user.isActive() || !user.getTenant().isActive()) {
            passwordEncoder.matches(request.password(), user.getPasswordHash());
            throw invalidCredentials();
        }
        if (user.isLocked(now)) {
            passwordEncoder.matches(request.password(), user.getPasswordHash());
            throw invalidCredentials();
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            boolean locked = user.registerFailedLogin(
                    now,
                    authProperties.maxFailedAttempts(),
                    authProperties.lockDuration()
            );
            userRepository.save(user);
            if (locked) {
                throw invalidCredentials();
            }
            throw invalidCredentials();
        }

        user.registerSuccessfulLogin();
        userRepository.save(user);
        return issueTokens(user, ipAddress, userAgent, now);
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public AuthResult refresh(String rawToken, String ipAddress, String userAgent) {
        rateLimiter.check("auth:source:" + ipAddress, authProperties.sourceRateLimitRequests());
        if (rawToken == null || rawToken.isBlank()) {
            throw invalidRefreshToken();
        }

        Instant now = clock.instant();
        RefreshToken storedToken = refreshTokenRepository.findByTokenHash(refreshTokenCodec.hash(rawToken))
                .orElseThrow(this::invalidRefreshToken);

        if (storedToken.isRevoked() || storedToken.isExpired(now)) {
            storedToken.revoke(now);
            throw invalidRefreshToken();
        }

        User user = storedToken.getUser();
        if (!user.isActive() || !user.getTenant().isActive() || user.isLocked(now)) {
            storedToken.revoke(now);
            throw invalidRefreshToken();
        }

        storedToken.revoke(now);
        return issueTokens(user, ipAddress, userAgent, now);
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(refreshTokenCodec.hash(rawToken))
                .ifPresent(token -> token.revoke(clock.instant()));
    }

    @Transactional(readOnly = true)
    public UserResponse me(AuthenticatedUser authenticatedUser) {
        User user = userRepository.findByIdAndTenant_Id(
                        authenticatedUser.userId(),
                        authenticatedUser.tenantId()
                )
                .filter(User::isActive)
                .orElseThrow(() -> new BusinessException(
                        HttpStatus.NOT_FOUND,
                        "RESOURCE_NOT_FOUND",
                        "Usuário não encontrado."
                ));
        return UserResponse.from(user);
    }

    private AuthResult issueTokens(User user, String ipAddress, String userAgent, Instant now) {
        String rawRefreshToken = refreshTokenCodec.generate();
        RefreshToken refreshToken = RefreshToken.create(
                user,
                refreshTokenCodec.hash(rawRefreshToken),
                now.plus(jwtProperties.refreshExpiration()),
                userAgent,
                ipAddress
        );
        refreshTokenRepository.save(refreshToken);

        LoginResponse response = new LoginResponse(
                tokenService.createAccessToken(user),
                tokenService.accessExpirationSeconds(),
                UserResponse.from(user)
        );
        return new AuthResult(response, rawRefreshToken);
    }

    private BusinessException invalidCredentials() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                "AUTH_INVALID_CREDENTIALS",
                "E-mail ou senha inválidos."
        );
    }

    private BusinessException invalidRefreshToken() {
        return new BusinessException(
                HttpStatus.UNAUTHORIZED,
                "AUTH_INVALID_REFRESH_TOKEN",
                "Sessão inválida ou expirada."
        );
    }
}
