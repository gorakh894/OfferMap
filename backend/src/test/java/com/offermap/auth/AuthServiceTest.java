package com.offermap.auth;

import com.offermap.auth.dto.AuthDtos.*;
import com.offermap.common.AuditService;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ConflictException;
import com.offermap.exception.ForbiddenException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import com.offermap.notification.EmailService;
import com.offermap.user.AccountStatus;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RefreshTokenRepository refreshTokenRepository;
    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private AuditService auditService;
    @Mock
    private EmailService emailService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder(4);
        jwtService = new JwtService("offermap-test-secret-key-at-least-32-chars-long-2026", 900000, 604800000);
        authService = new AuthService(
                userRepository,
                refreshTokenRepository,
                passwordEncoder,
                jwtService,
                authenticationManager,
                auditService,
                emailService
        );
    }

    @Test
    void registerCustomer_issuesTokensAndHashesPassword() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Aarav Patil");
        req.setEmail("Aarav@Example.com");
        req.setPassword("Secret@123");
        req.setRole(UserRole.CUSTOMER);

        when(userRepository.existsByEmailIgnoreCase("aarav@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId("user-1");
            return u;
        });

        AuthResponse response = authService.register(req);

        assertThat(response.getAccessToken()).isNotBlank();
        assertThat(response.getRefreshToken()).isNotBlank();
        assertThat(response.getUser().getEmail()).isEqualTo("aarav@example.com");
        assertThat(response.getUser().getRole()).isEqualTo(UserRole.CUSTOMER);
        assertThat(jwtService.isValid(response.getAccessToken())).isTrue();
        verify(refreshTokenRepository).save(any(RefreshToken.class));
        verify(auditService).log(any(), eq("aarav@example.com"), eq("USER_REGISTERED"), eq("USER"), any(), any());
    }

    @Test
    void registerPlatformAdmin_isForbidden() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Hacker");
        req.setEmail("admin@example.com");
        req.setPassword("Secret@123");
        req.setRole(UserRole.PLATFORM_ADMIN);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ForbiddenException.class);
        verify(userRepository, never()).save(any());
    }

    @Test
    void registerDuplicateEmail_throwsConflict() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Dup");
        req.setEmail("dup@example.com");
        req.setPassword("Secret@123");
        req.setRole(UserRole.INDEPENDENT_RETAILER);

        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void loginSuspendedUser_isForbidden() {
        User suspended = User.builder()
                .id("user-susp")
                .email("bad@example.com")
                .passwordHash(passwordEncoder.encode("Secret@123"))
                .fullName("Suspended User")
                .role(UserRole.CUSTOMER)
                .status(AccountStatus.SUSPENDED)
                .build();

        when(userRepository.findByEmailIgnoreCase("bad@example.com")).thenReturn(Optional.of(suspended));

        LoginRequest req = new LoginRequest();
        req.setEmail("bad@example.com");
        req.setPassword("Secret@123");

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(ForbiddenException.class);
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void loginSuspendedUser_withWrongPassword_doesNotLeakSuspensionStatus() {
        User suspended = User.builder()
                .id("user-susp")
                .email("bad@example.com")
                .passwordHash(passwordEncoder.encode("Secret@123"))
                .fullName("Suspended User")
                .role(UserRole.CUSTOMER)
                .status(AccountStatus.SUSPENDED)
                .build();

        when(userRepository.findByEmailIgnoreCase("bad@example.com")).thenReturn(Optional.of(suspended));
        when(authenticationManager.authenticate(any()))
                .thenThrow(new BadCredentialsException("Bad credentials"));

        LoginRequest req = new LoginRequest();
        req.setEmail("bad@example.com");
        req.setPassword("WrongPass@123");

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void forgotAndResetPassword_hashesResetTokenAndRevokesSessions() {
        User user = User.builder()
                .id("user-reset")
                .email("reset@example.com")
                .passwordHash("old-hash")
                .fullName("Reset User")
                .role(UserRole.CUSTOMER)
                .status(AccountStatus.ACTIVE)
                .build();

        when(userRepository.findByEmailIgnoreCase("reset@example.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        ForgotPasswordRequest forgotReq = new ForgotPasswordRequest();
        forgotReq.setEmail("reset@example.com");
        authService.forgotPassword(forgotReq);

        org.mockito.ArgumentCaptor<String> bodyCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(emailService).sendEmail(eq("reset@example.com"), anyString(), bodyCaptor.capture());
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("token=([^\\s&]+)")
                .matcher(bodyCaptor.getValue());
        assertThat(matcher.find()).isTrue();
        String rawResetToken = matcher.group(1);
        String expectedHash = jwtService.hashToken(rawResetToken);

        assertThat(user.getResetToken()).isEqualTo(expectedHash);
        assertThat(user.getResetToken()).isNotEqualTo(rawResetToken);

        when(userRepository.findByResetToken(expectedHash)).thenReturn(Optional.of(user));

        ResetPasswordRequest resetReq = new ResetPasswordRequest();
        resetReq.setToken(rawResetToken);
        resetReq.setNewPassword("NewStrong@123");
        authService.resetPassword(resetReq);

        assertThat(user.getResetToken()).isNull();
        assertThat(passwordEncoder.matches("NewStrong@123", user.getPasswordHash())).isTrue();
        verify(refreshTokenRepository).findByUserIdAndRevokedFalse("user-reset");
    }

    @Test
    void updateProfile_rejectsJavascriptAvatarUrl() {
        User user = User.builder()
                .id("user-4")
                .email("u4@example.com")
                .fullName("User Four")
                .role(UserRole.CUSTOMER)
                .status(AccountStatus.ACTIVE)
                .build();
        when(userRepository.findById("user-4")).thenReturn(Optional.of(user));

        UpdateProfileRequest req = new UpdateProfileRequest();
        req.setFullName("User Four");
        req.setAvatarUrl("javascript:alert(1)");

        assertThatThrownBy(() -> authService.updateProfile("user-4", req))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("avatarUrl");
    }

    @Test
    void refreshTokenRotation_revokesOldAndIssuesNew() {
        User user = User.builder()
                .id("user-2")
                .email("user@example.com")
                .passwordHash("hash")
                .fullName("User")
                .role(UserRole.CUSTOMER)
                .status(AccountStatus.ACTIVE)
                .build();

        String raw = "raw-refresh-token";
        RefreshToken existing = RefreshToken.builder()
                .id("rt-1")
                .userId(user.getId())
                .tokenHash(jwtService.hashToken(raw))
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(false)
                .build();

        when(refreshTokenRepository.findByTokenHash(jwtService.hashToken(raw))).thenReturn(Optional.of(existing));
        when(userRepository.findById(user.getId())).thenReturn(Optional.of(user));

        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken(raw);
        AuthResponse res = authService.refresh(req);

        assertThat(existing.isRevoked()).isTrue();
        assertThat(res.getRefreshToken()).isNotEqualTo(raw);
        verify(refreshTokenRepository, times(2)).save(any(RefreshToken.class));
    }

    @Test
    void refreshRevokedToken_throwsBadRequest() {
        String raw = "revoked-token";
        RefreshToken existing = RefreshToken.builder()
                .userId("user-3")
                .tokenHash(jwtService.hashToken(raw))
                .expiresAt(Instant.now().plusSeconds(3600))
                .revoked(true)
                .build();

        when(refreshTokenRepository.findByTokenHash(jwtService.hashToken(raw))).thenReturn(Optional.of(existing));

        RefreshRequest req = new RefreshRequest();
        req.setRefreshToken(raw);

        assertThatThrownBy(() -> authService.refresh(req))
                .isInstanceOf(BadRequestException.class);
        verify(refreshTokenRepository).findByUserIdAndRevokedFalse("user-3");
        verify(auditService).log(eq("user-3"), isNull(), eq("REFRESH_TOKEN_REUSE_DETECTED"), eq("USER"), eq("user-3"), any());
    }
}
