package com.offermap.auth;

import com.offermap.auth.dto.AuthDtos.*;
import com.offermap.common.AuditService;
import com.offermap.common.UrlValidation;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ConflictException;
import com.offermap.exception.ForbiddenException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.notification.EmailService;
import com.offermap.user.AccountStatus;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Set<UserRole> SELF_REGISTER_ROLES = Set.of(
            UserRole.CUSTOMER,
            UserRole.INDEPENDENT_RETAILER,
            UserRole.ORGANIZATION_ADMIN,
            UserRole.MALL_ADMIN
    );

    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final AuditService auditService;
    private final EmailService emailService;

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;

    public AuthResponse register(RegisterRequest request) {
        if (!SELF_REGISTER_ROLES.contains(request.getRole())) {
            throw new ForbiddenException("Self-registration is not allowed for role: " + request.getRole());
        }
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }

        User user = User.builder()
                .email(normalizedEmail)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .phone(request.getPhone())
                .role(request.getRole())
                .status(AccountStatus.ACTIVE)
                .emailVerified(false)
                .preferredCity(request.getPreferredCity() != null && !request.getPreferredCity().isBlank()
                        ? request.getPreferredCity().trim() : "Nashik")
                .preferredArea(request.getPreferredArea())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        user = userRepository.save(user);
        auditService.log(user.getId(), user.getEmail(), "USER_REGISTERED", "USER", user.getId(),
                Map.of("role", user.getRole().name()));

        emailService.sendEmail(
                user.getEmail(),
                "Welcome to OfferMap!",
                "Hi " + user.getFullName() + ", your OfferMap account has been created as " + user.getRole() + "."
        );

        return issueTokens(user);
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        // Verify password before exposing account status to prevent account enumeration
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        if (user.getStatus() == AccountStatus.SUSPENDED) {
            auditService.log(user.getId(), user.getEmail(), "SUSPENDED_LOGIN_BLOCKED", "USER", user.getId(), Map.of());
            throw new ForbiddenException("Your account has been suspended. Please contact support.");
        }

        auditService.log(user.getId(), user.getEmail(), "USER_LOGIN", "USER", user.getId(), Map.of());
        return issueTokens(user);
    }

    public AuthResponse refresh(RefreshRequest request) {
        String hash = jwtService.hashToken(request.getRefreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadRequestException("Invalid refresh token"));

        if (existing.isRevoked()) {
            // Replay of a rotated refresh token indicates possible theft — revoke entire token family
            revokeAllForUser(existing.getUserId());
            auditService.log(existing.getUserId(), null, "REFRESH_TOKEN_REUSE_DETECTED", "USER", existing.getUserId(), Map.of());
            throw new BadRequestException("Refresh token has been revoked. Please sign in again.");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Refresh token has expired");
        }

        User user = userRepository.findById(existing.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new ForbiddenException("Account is suspended");
        }

        existing.setRevoked(true);
        refreshTokenRepository.save(existing);

        return issueTokens(user);
    }

    public void logout(SecurityUser currentUser, LogoutRequest request) {
        if (request != null && request.getRefreshToken() != null && !request.getRefreshToken().isBlank()) {
            String hash = jwtService.hashToken(request.getRefreshToken());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(rt -> {
                rt.setRevoked(true);
                refreshTokenRepository.save(rt);
            });
        } else if (currentUser != null) {
            revokeAllForUser(currentUser.getId());
        }
        if (currentUser != null) {
            auditService.log(currentUser.getId(), currentUser.getEmail(), "USER_LOGOUT", "USER", currentUser.getId(), Map.of());
        }
    }

    public void forgotPassword(ForgotPasswordRequest request) {
        userRepository.findByEmailIgnoreCase(request.getEmail().trim()).ifPresent(user -> {
            String rawToken = UUID.randomUUID().toString();
            user.setResetToken(jwtService.hashToken(rawToken));
            user.setResetTokenExpiresAt(Instant.now().plusSeconds(3600));
            user.setUpdatedAt(Instant.now());
            userRepository.save(user);
            String resetLink = frontendUrl + "/reset-password?token=" + rawToken;
            emailService.sendEmail(
                    user.getEmail(),
                    "OfferMap Password Reset",
                    "Use this link within 1 hour to reset your password: " + resetLink
            );
            auditService.log(user.getId(), user.getEmail(), "PASSWORD_RESET_REQUESTED", "USER", user.getId(), Map.of());
        });
    }

    public void resetPassword(ResetPasswordRequest request) {
        String tokenHash = jwtService.hashToken(request.getToken().trim());
        User user = userRepository.findByResetToken(tokenHash)
                .orElseThrow(() -> new BadRequestException("Invalid or expired password reset token"));

        if (user.getResetTokenExpiresAt() == null || user.getResetTokenExpiresAt().isBefore(Instant.now())) {
            throw new BadRequestException("Password reset token has expired");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setResetToken(null);
        user.setResetTokenExpiresAt(null);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        revokeAllForUser(user.getId());
        auditService.log(user.getId(), user.getEmail(), "PASSWORD_RESET_COMPLETED", "USER", user.getId(), Map.of());
    }

    public UserProfileResponse getCurrentProfile(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User not found"));
        return toProfile(user);
    }

    public UserProfileResponse updateProfile(String userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User not found"));
        user.setFullName(request.getFullName().trim());
        user.setPhone(request.getPhone());
        if (request.getPreferredCity() != null && !request.getPreferredCity().isBlank()) {
            user.setPreferredCity(request.getPreferredCity().trim());
        }
        user.setPreferredArea(request.getPreferredArea());
        if (request.getAvatarUrl() != null) {
            user.setAvatarUrl(UrlValidation.sanitizeMediaUrl(request.getAvatarUrl(), "avatarUrl"));
        }
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
        return toProfile(user);
    }

    public void revokeAllForUser(String userId) {
        List<RefreshToken> active = refreshTokenRepository.findByUserIdAndRevokedFalse(userId);
        if (!active.isEmpty()) {
            active.forEach(rt -> rt.setRevoked(true));
            refreshTokenRepository.saveAll(active);
        }
    }

    private AuthResponse issueTokens(User user) {
        SecurityUser secUser = new SecurityUser(user);
        String accessToken = jwtService.generateAccessToken(secUser);
        String rawRefreshToken = jwtService.generateRawRefreshToken();

        RefreshToken refreshEntity = RefreshToken.builder()
                .userId(user.getId())
                .tokenHash(jwtService.hashToken(rawRefreshToken))
                .expiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()))
                .revoked(false)
                .createdAt(Instant.now())
                .build();
        refreshTokenRepository.save(refreshEntity);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(rawRefreshToken)
                .tokenType("Bearer")
                .expiresInMs(jwtService.getAccessExpirationMs())
                .user(toProfile(user))
                .build();
    }

    public static UserProfileResponse toProfile(User user) {
        return UserProfileResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phone(user.getPhone())
                .role(user.getRole())
                .status(user.getStatus())
                .emailVerified(user.isEmailVerified())
                .preferredCity(user.getPreferredCity())
                .preferredArea(user.getPreferredArea())
                .avatarUrl(user.getAvatarUrl())
                .createdAt(user.getCreatedAt())
                .build();
    }
}
