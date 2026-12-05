package com.offermap.branch;

import com.offermap.auth.SecurityUser;
import com.offermap.common.AuditService;
import com.offermap.exception.ForbiddenException;
import com.offermap.mall.MallRepository;
import com.offermap.notification.EmailService;
import com.offermap.organization.OrganizationRepository;
import com.offermap.organization.OrganizationService;
import com.offermap.shop.*;
import com.offermap.user.AccountStatus;
import com.offermap.user.User;
import com.offermap.user.UserRepository;
import com.offermap.user.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchServiceTest {

    @Mock private OrganizationRepository organizationRepository;
    @Mock private OrganizationService organizationService;
    @Mock private ShopRepository shopRepository;
    @Mock private ShopStaffRepository shopStaffRepository;
    @Mock private MallRepository mallRepository;
    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuditService auditService;
    @Mock private EmailService emailService;

    @InjectMocks
    private BranchService branchService;

    @Test
    void branchManagerCannotAccessUnassignedBranch() {
        String managerId = "mgr-1";
        SecurityUser manager = new SecurityUser(User.builder()
                .id(managerId)
                .email("mgr1@offermap.in")
                .role(UserRole.BRANCH_MANAGER)
                .status(AccountStatus.ACTIVE)
                .build());

        String otherBranchId = "branch-other";
        Shop otherBranch = Shop.builder()
                .id(otherBranchId)
                .name("Other Branch")
                .shopType(ShopType.BRANCH)
                .organizationId("org-1")
                .build();

        when(shopRepository.findById(otherBranchId)).thenReturn(Optional.of(otherBranch));
        when(shopStaffRepository.existsByShopIdAndUserIdAndStatus(otherBranchId, managerId, MemberStatus.ACTIVE))
                .thenReturn(false);

        assertThatThrownBy(() -> branchService.getBranch(otherBranchId, manager))
                .isInstanceOf(ForbiddenException.class);
    }
}
