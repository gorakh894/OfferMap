package com.offermap.auth.dto;

import com.offermap.user.AccountStatus;
import com.offermap.user.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

public final class AuthDtos {

    @Data
    public static class RegisterRequest {
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 150)
        private String fullName;

        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        private String password;

        @Size(max = 20)
        private String phone;

        @NotNull(message = "Role is required")
        private UserRole role;

        @Size(max = 100)
        private String preferredCity;

        @Size(max = 120)
        private String preferredArea;
    }

    @Data
    public static class LoginRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;

        @NotBlank(message = "Password is required")
        private String password;
    }

    @Data
    public static class RefreshRequest {
        @NotBlank(message = "Refresh token is required")
        private String refreshToken;
    }

    @Data
    public static class LogoutRequest {
        private String refreshToken;
    }

    @Data
    public static class ForgotPasswordRequest {
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        private String email;
    }

    @Data
    public static class ResetPasswordRequest {
        @NotBlank(message = "Reset token is required")
        private String token;

        @NotBlank(message = "New password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        private String newPassword;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserProfileResponse {
        private String id;
        private String email;
        private String fullName;
        private String phone;
        private UserRole role;
        private AccountStatus status;
        private boolean emailVerified;
        private String preferredCity;
        private String preferredArea;
        private String avatarUrl;
        private Instant createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AuthResponse {
        private String accessToken;
        private String refreshToken;
        private String tokenType;
        private long expiresInMs;
        private UserProfileResponse user;
    }

    @Data
    public static class UpdateProfileRequest {
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 150)
        private String fullName;

        @Size(max = 20)
        private String phone;

        @Size(max = 100)
        private String preferredCity;

        @Size(max = 120)
        private String preferredArea;

        @Size(max = 500)
        private String avatarUrl;
    }
}
