package com.offermap.admin;

import com.offermap.auth.CurrentUser;
import com.offermap.auth.SecurityUser;
import com.offermap.common.ApiResponse;
import com.offermap.common.AuditService;
import com.offermap.exception.BadRequestException;
import com.offermap.exception.ResourceNotFoundException;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private static final Set<String> ALLOWED_TARGETS = Set.of("OFFER", "SHOP", "MALL");

    private final ReportRepository reportRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<ReportResponse>> createReport(@Valid @RequestBody CreateReportRequest request) {
        String targetType = request.getTargetType().trim().toUpperCase();
        if (!ALLOWED_TARGETS.contains(targetType)) {
            throw new BadRequestException("targetType must be OFFER, SHOP, or MALL");
        }
        SecurityUser current = CurrentUser.require();
        User reporter = userRepository.findById(current.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        Report report = reportRepository.save(Report.builder()
                .reporterId(reporter.getId())
                .reporterEmail(reporter.getEmail())
                .targetType(targetType)
                .targetId(request.getTargetId())
                .reason(request.getReason().trim())
                .details(request.getDetails())
                .status("OPEN")
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build());

        auditService.log(reporter.getId(), reporter.getEmail(), "REPORT_CREATED", targetType, request.getTargetId(),
                Map.of("reason", report.getReason()));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Report submitted for moderation review", toResponse(report)));
    }

    public static ReportResponse toResponse(Report r) {
        return ReportResponse.builder()
                .id(r.getId())
                .reporterEmail(r.getReporterEmail())
                .targetType(r.getTargetType())
                .targetId(r.getTargetId())
                .reason(r.getReason())
                .details(r.getDetails())
                .status(r.getStatus())
                .resolutionNote(r.getResolutionNote())
                .resolvedAt(r.getResolvedAt())
                .createdAt(r.getCreatedAt())
                .build();
    }

    @Data
    public static class CreateReportRequest {
        @NotBlank
        private String targetType;
        @NotBlank
        private String targetId;
        @NotBlank
        @Size(max = 150)
        private String reason;
        private String details;
    }

    @Data
    @Builder
    public static class ReportResponse {
        private String id;
        private String reporterEmail;
        private String targetType;
        private String targetId;
        private String reason;
        private String details;
        private String status;
        private String resolutionNote;
        private Instant resolvedAt;
        private Instant createdAt;
    }
}
