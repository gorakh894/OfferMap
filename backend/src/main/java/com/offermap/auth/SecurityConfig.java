package com.offermap.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.offermap.common.ApiResponse;
import com.offermap.common.RateLimitingFilter;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

import java.io.IOException;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RateLimitingFilter rateLimitingFilter;
    private final CustomUserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .contentTypeOptions(Customizer.withDefaults())
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(ref -> ref.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'none'; frame-ancestors 'none'"))
                        .permissionsPolicyHeader(perm -> perm.policy("geolocation=(self)"))
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((req, res, authEx) ->
                                writeJsonError(res, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required"))
                        .accessDeniedHandler((req, res, accessEx) ->
                                writeJsonError(res, HttpServletResponse.SC_FORBIDDEN, "You do not have permission to access this resource"))
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/v1/auth/register", "/api/v1/auth/login",
                                "/api/v1/auth/refresh", "/api/v1/auth/forgot-password",
                                "/api/v1/auth/reset-password").permitAll()
                        .requestMatchers("/api/v1/health", "/uploads/**").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        // Private /my endpoints must precede wildcard GET matchers
                        .requestMatchers(HttpMethod.GET, "/api/v1/offers/my", "/api/v1/shops/my", "/api/v1/malls/my").authenticated()
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/offers", "/api/v1/offers/nearby", "/api/v1/offers/featured", "/api/v1/offers/*",
                                "/api/v1/shops/nearby", "/api/v1/shops/*", "/api/v1/shops/*/offers",
                                "/api/v1/malls", "/api/v1/malls/*", "/api/v1/malls/*/shops", "/api/v1/malls/*/offers",
                                "/api/v1/categories", "/api/v1/locations/**"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/offers/*/track").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/branches/invitations/accept").permitAll()
                        .requestMatchers("/api/v1/admin/**").hasRole("PLATFORM_ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/v1/categories/all").hasRole("PLATFORM_ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/categories/**").hasRole("PLATFORM_ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/categories/**").hasRole("PLATFORM_ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/branches/*/offers", "/api/v1/shops/*/offers")
                        .hasAnyRole("INDEPENDENT_RETAILER", "BRANCH_MANAGER", "MALL_ADMIN", "PLATFORM_ADMIN")
                        .requestMatchers("/api/v1/organizations/**")
                        .hasAnyRole("ORGANIZATION_ADMIN", "BRANCH_MANAGER", "PLATFORM_ADMIN")
                        .requestMatchers("/api/v1/branches/**")
                        .hasAnyRole("ORGANIZATION_ADMIN", "BRANCH_MANAGER", "PLATFORM_ADMIN")
                        .anyRequest().authenticated()
                )
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(rateLimitingFilter, UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    private void writeJsonError(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(message)));
    }
}
