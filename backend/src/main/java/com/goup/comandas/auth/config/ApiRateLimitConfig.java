package com.goup.comandas.auth.config;

import com.goup.comandas.auth.security.AuthenticatedUser;
import com.goup.comandas.auth.service.LoginRateLimiter;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.HandlerInterceptor;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Configuration
public class ApiRateLimitConfig implements WebMvcConfigurer {
    private final LoginRateLimiter limiter;
    private final AuthProperties properties;

    public ApiRateLimitConfig(LoginRateLimiter limiter, AuthProperties properties) {
        this.limiter = limiter;
        this.properties = properties;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        HandlerInterceptor interceptor = new HandlerInterceptor() {
            @Override
            public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
                var authentication = SecurityContextHolder.getContext().getAuthentication();
                if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
                    limiter.check("api:user:" + user.userId(), properties.apiRateLimitRequests(), "API_RATE_LIMITED");
                }
                return true;
            }
        };
        registry.addInterceptor(interceptor).addPathPatterns("/api/v1/**");
    }
}
