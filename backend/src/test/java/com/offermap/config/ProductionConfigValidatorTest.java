package com.offermap.config;

import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductionConfigValidatorTest {

    @Mock
    private UserRepository userRepository;

    @Test
    void rejectsDevJwtSecretInProduction() {
        ProductionConfigValidator validator = new ProductionConfigValidator();
        ReflectionTestUtils.setField(validator, "jwtSecret", "offermap-local-dev-jwt-secret-key-minimum-32-chars-2026-nashik");
        ReflectionTestUtils.setField(validator, "mongoUri", "mongodb+srv://cluster.mongodb.net/offermap");

        var runner = validator.validateProductionSettings(userRepository, new BCryptPasswordEncoder(4));
        assertThatThrownBy(() -> runner.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void rejectsDevSeedDataFlagInProduction() {
        ProductionConfigValidator validator = new ProductionConfigValidator();
        ReflectionTestUtils.setField(validator, "jwtSecret", "a-very-strong-production-secret-key-with-32-plus-bytes");
        ReflectionTestUtils.setField(validator, "mongoUri", "mongodb+srv://cluster.mongodb.net/offermap");
        ReflectionTestUtils.setField(validator, "seedDevData", true);

        var runner = validator.validateProductionSettings(userRepository, new BCryptPasswordEncoder(4));
        assertThatThrownBy(() -> runner.run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("app.seed.dev-data");
    }

    @Test
    void bootstrapsAdminOnlyWhenNoPlatformAdminExists() throws Exception {
        ProductionConfigValidator validator = new ProductionConfigValidator();
        ReflectionTestUtils.setField(validator, "jwtSecret", "a-very-strong-production-secret-key-with-32-plus-bytes");
        ReflectionTestUtils.setField(validator, "mongoUri", "mongodb+srv://cluster.mongodb.net/offermap");
        ReflectionTestUtils.setField(validator, "cloudinaryCloudName", "my-cloud");
        ReflectionTestUtils.setField(validator, "bootstrapAdminEmail", "owner@offermap.in");
        ReflectionTestUtils.setField(validator, "bootstrapAdminPassword", "StrongAdminPass@2026");

        when(userRepository.countByRole(UserRole.PLATFORM_ADMIN)).thenReturn(0L);

        validator.validateProductionSettings(userRepository, new BCryptPasswordEncoder(4)).run(null);

        verify(userRepository).save(any(User.class));
    }
}
