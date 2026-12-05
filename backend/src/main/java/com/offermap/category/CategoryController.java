package com.offermap.category;

import com.offermap.auth.CurrentUser;
import com.offermap.auth.SecurityUser;
import com.offermap.common.ApiResponse;
import com.offermap.common.AuditService;
import com.offermap.common.SlugUtils;
import com.offermap.exception.ConflictException;
import com.offermap.exception.ResourceNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryRepository categoryRepository;
    private final AuditService auditService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<Category>>> listActive() {
        return ResponseEntity.ok(ApiResponse.ok(categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc()));
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<List<Category>>> listAll() {
        return ResponseEntity.ok(ApiResponse.ok(categoryRepository.findAllByOrderByDisplayOrderAscNameAsc()));
    }

    @PostMapping
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<Category>> create(@Valid @RequestBody CategoryRequest request) {
        if (categoryRepository.existsByNameIgnoreCase(request.getName().trim())) {
            throw new ConflictException("Category already exists");
        }
        Category category = Category.builder()
                .name(request.getName().trim())
                .slug(SlugUtils.toUniqueSlug(request.getName()))
                .description(request.getDescription())
                .iconName(request.getIconName() != null ? request.getIconName() : "Tag")
                .displayOrder(request.getDisplayOrder() != null ? request.getDisplayOrder() : 0)
                .active(request.getActive() == null || request.getActive())
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        category = categoryRepository.save(category);
        SecurityUser actor = CurrentUser.require();
        auditService.log(actor.getId(), actor.getEmail(), "CATEGORY_CREATED", "CATEGORY", category.getId(),
                Map.of("name", category.getName()));
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Category created", category));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('PLATFORM_ADMIN')")
    public ResponseEntity<ApiResponse<Category>> update(@PathVariable String id, @Valid @RequestBody CategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        category.setName(request.getName().trim());
        category.setDescription(request.getDescription());
        if (request.getIconName() != null) category.setIconName(request.getIconName());
        if (request.getDisplayOrder() != null) category.setDisplayOrder(request.getDisplayOrder());
        if (request.getActive() != null) category.setActive(request.getActive());
        category.setUpdatedAt(Instant.now());
        category = categoryRepository.save(category);
        SecurityUser actor = CurrentUser.require();
        auditService.log(actor.getId(), actor.getEmail(), "CATEGORY_UPDATED", "CATEGORY", category.getId(),
                Map.of("name", category.getName()));
        return ResponseEntity.ok(ApiResponse.ok("Category updated", category));
    }

    @Data
    public static class CategoryRequest {
        @NotBlank
        @Size(max = 100)
        private String name;
        @Size(max = 300)
        private String description;
        @Size(max = 60)
        private String iconName;
        private Integer displayOrder;
        private Boolean active;
    }
}
