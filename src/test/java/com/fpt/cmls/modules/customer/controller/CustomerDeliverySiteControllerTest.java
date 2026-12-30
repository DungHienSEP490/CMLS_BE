package com.fpt.cmls.modules.customer.controller;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.common.exception.GlobalExceptionHandler;
import com.fpt.cmls.modules.customer.dto.request.CreateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteStatusRequest;
import com.fpt.cmls.modules.customer.dto.response.CustomerDeliverySiteResponse;
import com.fpt.cmls.modules.customer.model.enums.RoadAccessType;
import com.fpt.cmls.modules.customer.service.CustomerDeliverySiteService;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.security.config.SecurityConfig;
import com.fpt.cmls.security.jwt.JwtAccessDeniedHandler;
import com.fpt.cmls.security.jwt.JwtAuthenticationEntryPoint;
import com.fpt.cmls.security.jwt.JwtAuthenticationFilter;
import com.fpt.cmls.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CustomerDeliverySiteController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtAuthenticationFilter.class,
        JwtAuthenticationEntryPoint.class,
        JwtAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "cmls.security.jwt.secret=Y21scy10ZXN0LWp3dC1zZWNyZXQta2V5LXdpdGgtMzItYnl0ZXMtbWluaW11bS1sZW5ndGg=",
        "cmls.security.jwt.access-token-expiration-ms=60000",
        "cmls.security.jwt.issuer=cmls-test"
})
class CustomerDeliverySiteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private CustomerDeliverySiteService customerDeliverySiteService;

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "SALES", "ACCOUNTANT", "DISPATCHER"})
    void getDeliverySites_withAllowedRoles_returns200(UserRole role) throws Exception {
        CustomerDeliverySiteResponse site = CustomerDeliverySiteResponse.builder()
                .id(10L)
                .siteName("Nam Hoa Xuan Project")
                .address("Lot B2-15 Minh Mang")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(true)
                .isActive(true)
                .build();
        when(customerDeliverySiteService.getDeliverySites(1L, null)).thenReturn(List.of(site));

        mockMvc.perform(get("/api/customers/1/delivery-sites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data[0].siteName").value("Nam Hoa Xuan Project"))
                .andExpect(jsonPath("$.data[0].roadAccessType").value("LARGE_TRUCK"));
    }

    @Test
    void getDeliverySites_withDriverRole_returns403() throws Exception {
        mockMvc.perform(get("/api/customers/1/delivery-sites")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.DRIVER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));

        verifyNoInteractions(customerDeliverySiteService);
    }

    @Test
    void getDeliverySites_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/customers/1/delivery-sites"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_401"));

        verifyNoInteractions(customerDeliverySiteService);
    }

    @Test
    void getDeliverySites_withIsActiveParam_passesFilterToService() throws Exception {
        when(customerDeliverySiteService.getDeliverySites(1L, true)).thenReturn(List.of());

        mockMvc.perform(get("/api/customers/1/delivery-sites")
                        .param("isActive", "true")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.DISPATCHER)))
                .andExpect(status().isOk());

        verify(customerDeliverySiteService).getDeliverySites(1L, true);
    }

    @Test
    void getDeliverySite_whenSiteNotFound_returns404() throws Exception {
        when(customerDeliverySiteService.getDeliverySite(1L, 999L))
                .thenThrow(new BusinessException(ErrorCode.DELIVERY_SITE_NOT_FOUND, "Delivery site not found"));

        mockMvc.perform(get("/api/customers/1/delivery-sites/999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.SALES)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CUSTOMER_SITE_404"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "SALES"})
    void createDeliverySite_withAllowedRoles_returns201(UserRole role) throws Exception {
        CustomerDeliverySiteResponse created = CustomerDeliverySiteResponse.builder()
                .id(20L)
                .siteName("Hoa Khanh Alley")
                .address("K124/18 Au Co")
                .roadAccessType(RoadAccessType.SMALL_TRUCK_ALLEY)
                .isDefault(false)
                .isActive(true)
                .build();
        when(customerDeliverySiteService.createDeliverySite(eq(1L), any(CreateCustomerDeliverySiteRequest.class)))
                .thenReturn(created);

        String body = """
                {
                  "siteName": "Hoa Khanh Alley",
                  "address": "K124/18 Au Co",
                  "roadAccessType": "SMALL_TRUCK_ALLEY",
                  "contactPhone": "0905888999"
                }
                """;

        mockMvc.perform(post("/api/customers/1/delivery-sites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(20))
                .andExpect(jsonPath("$.data.roadAccessType").value("SMALL_TRUCK_ALLEY"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ACCOUNTANT", "DISPATCHER", "DRIVER"})
    void createDeliverySite_withForbiddenRoles_returns403(UserRole role) throws Exception {
        String body = """
                {
                  "siteName": "Hoa Khanh Alley",
                  "address": "K124/18 Au Co",
                  "roadAccessType": "SMALL_TRUCK_ALLEY"
                }
                """;

        mockMvc.perform(post("/api/customers/1/delivery-sites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));

        verifyNoInteractions(customerDeliverySiteService);
    }

    @Test
    void createDeliverySite_withInvalidPayload_returns400WithFieldErrors() throws Exception {
        String invalidBody = """
                {
                  "siteName": "",
                  "address": "",
                  "contactPhone": "abc"
                }
                """;

        mockMvc.perform(post("/api/customers/1/delivery-sites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.SALES)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"))
                .andExpect(jsonPath("$.fieldErrors.siteName").exists())
                .andExpect(jsonPath("$.fieldErrors.address").exists())
                .andExpect(jsonPath("$.fieldErrors.roadAccessType").exists())
                .andExpect(jsonPath("$.fieldErrors.contactPhone").exists());

        verifyNoInteractions(customerDeliverySiteService);
    }

    @Test
    void updateDeliverySite_withValidPayload_returns200() throws Exception {
        CustomerDeliverySiteResponse updated = CustomerDeliverySiteResponse.builder()
                .id(10L)
                .siteName("Updated Site")
                .address("K88 Nguyen Luong Bang")
                .roadAccessType(RoadAccessType.SMALL_TRUCK_ALLEY)
                .isDefault(true)
                .isActive(true)
                .build();
        when(customerDeliverySiteService.updateDeliverySite(
                eq(1L),
                eq(10L),
                any(UpdateCustomerDeliverySiteRequest.class))).thenReturn(updated);

        String body = """
                {
                  "siteName": "Updated Site",
                  "address": "K88 Nguyen Luong Bang",
                  "roadAccessType": "SMALL_TRUCK_ALLEY",
                  "isDefault": true
                }
                """;

        mockMvc.perform(put("/api/customers/1/delivery-sites/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.roadAccessType").value("SMALL_TRUCK_ALLEY"))
                .andExpect(jsonPath("$.data.isDefault").value(true));
    }

    @Test
    void setDefaultDeliverySite_whenInactiveSite_returns409() throws Exception {
        when(customerDeliverySiteService.setDefaultDeliverySite(1L, 10L))
                .thenThrow(new BusinessException(
                        ErrorCode.DELIVERY_SITE_INACTIVE_DEFAULT,
                        "Cannot set inactive delivery site as default"));

        mockMvc.perform(patch("/api/customers/1/delivery-sites/10/default")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.SALES)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CUSTOMER_SITE_409_INACTIVE_DEFAULT"));
    }

    @Test
    void updateDeliverySiteStatus_whenDeactivated_returns200() throws Exception {
        CustomerDeliverySiteResponse deactivated = CustomerDeliverySiteResponse.builder()
                .id(10L)
                .siteName("Completed Site")
                .address("789 Le Duan")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(false)
                .isActive(false)
                .build();
        when(customerDeliverySiteService.updateDeliverySiteStatus(
                eq(1L),
                eq(10L),
                any(UpdateCustomerDeliverySiteStatusRequest.class))).thenReturn(deactivated);

        String body = """
                {
                  "isActive": false,
                  "reason": "Construction completed"
                }
                """;

        mockMvc.perform(patch("/api/customers/1/delivery-sites/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.SALES)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.isActive").value(false))
                .andExpect(jsonPath("$.data.isDefault").value(false));
    }

    @Test
    void updateDeliverySiteStatus_withMissingIsActive_returns400() throws Exception {
        mockMvc.perform(patch("/api/customers/1/delivery-sites/10/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"))
                .andExpect(jsonPath("$.fieldErrors.isActive").exists());

        verifyNoInteractions(customerDeliverySiteService);
    }

    @Test
    void getDeliverySite_withNonPositiveIds_returns400() throws Exception {
        mockMvc.perform(get("/api/customers/0/delivery-sites/-1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"));

        verifyNoInteractions(customerDeliverySiteService);
    }

    private String tokenFor(UserRole role) {
        return jwtTokenProvider.generateAccessToken(1L, role.name().toLowerCase(), role.name(), role);
    }
}
