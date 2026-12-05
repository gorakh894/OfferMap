package com.offermap.config;

import com.offermap.user.AccountStatus;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

@Slf4j
@Configuration
@Profile("prod")
@RequiredArgsConstructor
public class ProductionConfigValidator {

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Value("${spring.data.mongodb.uri}")
    private String mongoUri;

    @Value("${app.cloudinary.cloud-name:}")
    private String cloudinaryCloudName;

    @Value("${app.admin.bootstrap-email:}")
    private String bootstrapAdminEmail;

    @Value("${app.admin.bootstrap-password:}")
    private String bootstrapAdminPassword;

    @Value("${app.seed.dev-data:false}")
    private boolean seedDevData;

    @Bean
    public ApplicationRunner validateProductionSettings(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (seedDevData) {
                throw new IllegalStateException("Production startup aborted: app.seed.dev-data must be false in production");
            }
            if (!StringUtils.hasText(jwtSecret)
                    || jwtSecret.contains("offermap-local-dev")
                    || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
                throw new IllegalStateException("Production startup aborted: JWT_SECRET must be at least 32 bytes and must not use the dev secret");
            }
            if (!StringUtils.hasText(mongoUri) || mongoUri.contains("localhost") || mongoUri.contains("127.0.0.1")) {
                log.warn("Production profile is using a localhost MongoDB URI. Configure MONGODB_URI for MongoDB Atlas in cloud deployments.");
            }
            if (!StringUtils.hasText(cloudinaryCloudName)) {
                log.warn("Cloudinary is not configured. Uploaded images will use container-local storage which is ephemeral on Render.");
            }

            if (StringUtils.hasText(bootstrapAdminEmail) && StringUtils.hasText(bootstrapAdminPassword)) {
                if (userRepository.countByRole(UserRole.PLATFORM_ADMIN) == 0) {
                    String normalized = bootstrapAdminEmail.trim().toLowerCase();
                    userRepository.save(User.builder()
                            .email(normalized)
                            .passwordHash(passwordEncoder.encode(bootstrapAdminPassword))
                            .fullName("OfferMap Platform Admin")
                            .role(UserRole.PLATFORM_ADMIN)
                            .status(AccountStatus.ACTIVE)
                            .emailVerified(true)
                            .preferredCity("Nashik")
                            .createdAt(Instant.now())
                            .updatedAt(Instant.now())
                            .build());
                    log.info("Bootstrapped initial PLATFORM_ADMIN account for {}", normalized);
                }
            }
        };
    }
}
