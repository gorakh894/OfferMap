package com.offermap.security;

import com.offermap.admin.AdminController;
import com.offermap.admin.AdminService;
import com.offermap.auth.AuthController;
import com.offermap.auth.AuthService;
import com.offermap.auth.CustomUserDetailsService;
import com.offermap.auth.JwtService;
import com.offermap.auth.SecurityConfig;
import com.offermap.branch.BranchController;
import com.offermap.branch.BranchService;
import com.offermap.common.PageResponse;
import com.offermap.common.RateLimitingFilter;
import com.offermap.offer.OfferController;
import com.offermap.offer.OfferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        OfferController.class,
        AdminController.class,
        BranchController.class,
        AuthController.class
})
@Import({SecurityConfig.class, RateLimitingFilter.class})
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean private OfferService offerService;
    @MockitoBean private AdminService adminService;
    @MockitoBean private BranchService branchService;
    @MockitoBean private AuthService authService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService customUserDetailsService;

    @Test
    void publicNearbyOffers_accessibleWithoutAuthentication() throws Exception {
        when(offerService.getNearbyOffers(anyDouble(), anyDouble(), anyDouble(), any(), any(), any(), any(), any(), any(), anyInt(), anyInt(), any()))
                .thenReturn(PageResponse.<com.offermap.offer.dto.OfferDtos.OfferResponse>builder()
                        .content(List.of()).page(0).size(12).totalElements(0).totalPages(0).last(true).build());

        mockMvc.perform(get("/api/v1/offers/nearby")
                        .param("latitude", "19.9975")
                        .param("longitude", "73.7898")
                        .param("radius", "5"))
                .andExpect(status().isOk());
    }

    @Test
    void adminDashboard_requiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customer_cannotAccessAdminOrBranchEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/admin/dashboard"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/branches/my"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PLATFORM_ADMIN")
    void platformAdmin_canAccessAdminDashboard() throws Exception {
        when(adminService.getDashboard()).thenReturn(AdminService.AdminDashboardResponse.builder()
                .totalUsers(10).verifiedShops(5).totalActiveOffers(12).build());

        mockMvc.perform(get("/api/v1/admin/dashboard"))
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "INDEPENDENT_RETAILER")
    void retailer_cannotAccessAdminEndpoints() throws Exception {
        mockMvc.perform(get("/api/v1/admin/verification/pending"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ORGANIZATION_ADMIN")
    void organizationAdmin_cannotCreateBranchOffer() throws Exception {
        mockMvc.perform(post("/api/v1/branches/00000000-0000-0000-0000-000000000001/offers")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void privateMyOffersEndpoint_requiresAuthenticationEvenWithWildcardOfferPermit() throws Exception {
        mockMvc.perform(get("/api/v1/offers/my"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void customer_cannotListMyRetailerOffers() throws Exception {
        mockMvc.perform(get("/api/v1/offers/my"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "INDEPENDENT_RETAILER")
    void branchManagersList_isForbiddenForIndependentRetailer() throws Exception {
        mockMvc.perform(get("/api/v1/branches/branch-1/managers"))
                .andExpect(status().isForbidden());
    }
}
