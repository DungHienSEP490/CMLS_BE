package com.fpt.cmls.modules.customer.controller;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.common.exception.GlobalExceptionHandler;
import com.fpt.cmls.modules.customer.dto.CreateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.CustomerDebtSummaryResponse;
import com.fpt.cmls.modules.customer.dto.CustomerDeliverySiteResponse;
import com.fpt.cmls.modules.customer.dto.CustomerDetailResponse;
import com.fpt.cmls.modules.customer.dto.CustomerListItemResponse;
import com.fpt.cmls.modules.customer.dto.UpdateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.UpdateCustomerStatusRequest;
import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
import com.fpt.cmls.modules.customer.model.enums.RoadAccessType;
import com.fpt.cmls.modules.customer.service.CustomerService;
import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import com.fpt.cmls.modules.user.service.UserService;
import com.fpt.cmls.security.config.SecurityConfig;
import com.fpt.cmls.security.jwt.JwtAccessDeniedHandler;
import com.fpt.cmls.security.jwt.JwtAuthenticationEntryPoint;
import com.fpt.cmls.security.jwt.JwtAuthenticationFilter;
import com.fpt.cmls.security.jwt.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CustomerController.class)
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
class CustomerControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockitoBean
    private CustomerService customerService;

    @MockitoBean
    private UserService userService;

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "SALES", "ACCOUNTANT"})
    void getCustomers_withAllowedRoles_returns200(UserRole role) throws Exception {
        PageResponse<CustomerListItemResponse> emptyPage = PageResponse.<CustomerListItemResponse>builder()
                .items(List.of())
                .page(0)
                .size(20)
                .totalElements(0)
                .totalPages(0)
                .first(true)
                .last(true)
                .build();
        when(customerService.getCustomers(any(), any(), any(), anyInt(), anyInt(), anyString(), anyString()))
                .thenReturn(emptyPage);

        String token = tokenFor(role);

        mockMvc.perform(get("/api/customers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.items").isArray())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"DRIVER", "DISPATCHER"})
    void getCustomers_withForbiddenRoles_returns403(UserRole role) throws Exception {
        String token = tokenFor(role);

        mockMvc.perform(get("/api/customers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));

        verifyNoInteractions(customerService);
    }

    @Test
    void getCustomers_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_401"));

        verifyNoInteractions(customerService);
    }

    @Test
    void getCustomers_withInvalidTier_returns400() throws Exception {
        String token = tokenFor(UserRole.ADMIN);

        mockMvc.perform(get("/api/customers")
                        .param("tier", "INVALID_TIER")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_400_REQUEST"));

        verifyNoInteractions(customerService);
    }

    @Test
    void getCustomers_withInvalidStatus_returns400() throws Exception {
        String token = tokenFor(UserRole.SALES);

        mockMvc.perform(get("/api/customers")
                        .param("status", "UNKNOWN_STATUS")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_400_REQUEST"));

        verifyNoInteractions(customerService);
    }

    @Test
    void getCustomers_withNegativePage_returns400() throws Exception {
        String token = tokenFor(UserRole.ACCOUNTANT);

        mockMvc.perform(get("/api/customers")
                        .param("page", "-1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"));

        verifyNoInteractions(customerService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "101"})
    void getCustomers_withOutOfRangeSize_returns400(String size) throws Exception {
        String token = tokenFor(UserRole.ADMIN);

        mockMvc.perform(get("/api/customers")
                        .param("size", size)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"));

        verifyNoInteractions(customerService);
    }

    @Test
    void getCustomers_withoutParams_usesDefaultPaginationAndSorting() throws Exception {
        PageResponse<CustomerListItemResponse> emptyPage = PageResponse.<CustomerListItemResponse>builder()
                .items(List.of())
                .page(0)
                .size(20)
                .totalElements(0)
                .totalPages(0)
                .first(true)
                .last(true)
                .build();
        when(customerService.getCustomers(any(), any(), any(), anyInt(), anyInt(), anyString(), anyString()))
                .thenReturn(emptyPage);

        String token = tokenFor(UserRole.SALES);

        mockMvc.perform(get("/api/customers")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk());

        verify(customerService).getCustomers(null, null, null, 0, 20, "createdAt", "desc");
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "SALES", "ACCOUNTANT"})
    void getCustomerDetail_withAllowedRoles_returns200WithSitesAndDebtSummary(UserRole role) throws Exception {
        CustomerDetailResponse detail = CustomerDetailResponse.builder()
                .id(1L)
                .customerCode("KH-NT01")
                .name("Nhà thầu Xây dựng Minh Phát")
                .tier(CustomerTier.CONTRACTOR)
                .status(CustomerStatus.ACTIVE)
                .creditLimit(new BigDecimal("300000000"))
                .currentDebt(new BigDecimal("78400000"))
                .deliverySites(List.of(
                        CustomerDeliverySiteResponse.builder()
                                .id(10L)
                                .siteName("Công trình Khu đô thị Nam Hòa Xuân")
                                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                                .isDefault(true)
                                .isActive(true)
                                .build()
                ))
                .debtSummary(CustomerDebtSummaryResponse.builder()
                        .currentDebt(new BigDecimal("78400000"))
                        .totalCreditExposure(new BigDecimal("78400000"))
                        .creditRiskStatus("NORMAL")
                        .isOverdue(false)
                        .build())
                .build();
        when(customerService.getCustomerDetail(1L)).thenReturn(detail);

        mockMvc.perform(get("/api/customers/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.customerCode").value("KH-NT01"))
                .andExpect(jsonPath("$.data.deliverySites[0].siteName").value("Công trình Khu đô thị Nam Hòa Xuân"))
                .andExpect(jsonPath("$.data.debtSummary.currentDebt").value(78400000))
                .andExpect(jsonPath("$.data.debtSummary.creditRiskStatus").value("NORMAL"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"DRIVER", "DISPATCHER"})
    void getCustomerDetail_withForbiddenRoles_returns403(UserRole role) throws Exception {
        mockMvc.perform(get("/api/customers/1")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));

        verifyNoInteractions(customerService);
    }

    @Test
    void getCustomerDetail_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/customers/1"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_401"));

        verifyNoInteractions(customerService);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1"})
    void getCustomerDetail_withNonPositiveId_returns400(String id) throws Exception {
        mockMvc.perform(get("/api/customers/" + id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"));

        verifyNoInteractions(customerService);
    }

    @Test
    void getCustomerDetail_whenNotFound_returns404() throws Exception {
        when(customerService.getCustomerDetail(999L))
                .thenThrow(new BusinessException(ErrorCode.CUSTOMER_NOT_FOUND, "Customer not found with id: 999"));

        mockMvc.perform(get("/api/customers/999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.SALES)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CUSTOMER_404"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "SALES"})
    void createCustomer_withAllowedRoles_returns201(UserRole role) throws Exception {
        CustomerListItemResponse created = CustomerListItemResponse.builder()
                .id(10L)
                .customerCode("KH-NT02")
                .name("Nhà thầu Hải Vân")
                .tier(CustomerTier.CONTRACTOR)
                .phone("0905123456")
                .creditLimit(new BigDecimal("300000000"))
                .currentDebt(BigDecimal.ZERO)
                .paymentTermDays(30)
                .status(CustomerStatus.ACTIVE)
                .build();
        when(customerService.createCustomer(any(CreateCustomerRequest.class))).thenReturn(created);

        String body = """
                {
                  "customerCode": "KH-NT02",
                  "name": "Nhà thầu Hải Vân",
                  "tier": "CONTRACTOR",
                  "phone": "0905123456",
                  "creditLimit": 300000000
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.customerCode").value("KH-NT02"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ACCOUNTANT", "DRIVER", "DISPATCHER"})
    void createCustomer_withForbiddenRoles_returns403(UserRole role) throws Exception {
        String body = """
                {
                  "customerCode": "KH-NT02",
                  "name": "Nhà thầu Hải Vân",
                  "tier": "CONTRACTOR",
                  "phone": "0905123456"
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));

        verifyNoInteractions(customerService);
    }

    @Test
    void createCustomer_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_401"));

        verifyNoInteractions(customerService);
    }

    @Test
    void createCustomer_withInvalidPayload_returns400WithFieldErrors() throws Exception {
        String invalidBody = """
                {
                  "customerCode": "",
                  "name": "",
                  "phone": "abc",
                  "email": "not-an-email",
                  "creditLimit": -100
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.SALES)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"))
                .andExpect(jsonPath("$.fieldErrors.customerCode").exists())
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.tier").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.creditLimit").exists());

        verifyNoInteractions(customerService);
    }

    @Test
    void createCustomer_whenDuplicateCode_returns409() throws Exception {
        when(customerService.createCustomer(any(CreateCustomerRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.CUSTOMER_CODE_DUPLICATE, "Customer code 'KH-NT01' already exists"));

        String body = """
                {
                  "customerCode": "KH-NT01",
                  "name": "Trùng mã",
                  "tier": "CONTRACTOR",
                  "phone": "0913222333"
                }
                """;

        mockMvc.perform(post("/api/customers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CUSTOMER_409_CODE_DUPLICATE"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "SALES"})
    void updateCustomer_withAllowedRoles_returns200(UserRole role) throws Exception {
        CustomerListItemResponse updated = CustomerListItemResponse.builder()
                .id(1L)
                .customerCode("KH-NT01")
                .name("Nhà thầu Minh Phát Mới")
                .tier(CustomerTier.CONTRACTOR)
                .phone("0913222333")
                .creditLimit(new BigDecimal("300000000"))
                .currentDebt(new BigDecimal("78400000"))
                .paymentTermDays(30)
                .status(CustomerStatus.ACTIVE)
                .build();
        when(customerService.updateCustomer(any(Long.class), any(UpdateCustomerRequest.class)))
                .thenReturn(updated);

        String body = """
                {
                  "name": "Nhà thầu Minh Phát Mới",
                  "tier": "CONTRACTOR",
                  "phone": "0913222333"
                }
                """;

        mockMvc.perform(put("/api/customers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.name").value("Nhà thầu Minh Phát Mới"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ACCOUNTANT", "DRIVER", "DISPATCHER"})
    void updateCustomer_withForbiddenRoles_returns403(UserRole role) throws Exception {
        String body = """
                {
                  "name": "Nhà thầu Minh Phát Mới",
                  "tier": "CONTRACTOR",
                  "phone": "0913222333"
                }
                """;

        mockMvc.perform(put("/api/customers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));

        verifyNoInteractions(customerService);
    }

    @Test
    void updateCustomer_withoutToken_returns401() throws Exception {
        mockMvc.perform(put("/api/customers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_401"));

        verifyNoInteractions(customerService);
    }

    @Test
    void updateCustomer_withInvalidPayload_returns400WithFieldErrors() throws Exception {
        String invalidBody = """
                {
                  "name": "",
                  "phone": "abc",
                  "email": "bad-email",
                  "paymentTermDays": -1
                }
                """;

        mockMvc.perform(put("/api/customers/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.SALES)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"))
                .andExpect(jsonPath("$.fieldErrors.name").exists())
                .andExpect(jsonPath("$.fieldErrors.tier").exists())
                .andExpect(jsonPath("$.fieldErrors.phone").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.paymentTermDays").exists());

        verifyNoInteractions(customerService);
    }

    @Test
    void updateCustomer_whenNotFound_returns404() throws Exception {
        when(customerService.updateCustomer(any(Long.class), any(UpdateCustomerRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.CUSTOMER_NOT_FOUND, "Customer not found with id: 999"));

        String body = """
                {
                  "name": "Nhà thầu Minh Phát Mới",
                  "tier": "CONTRACTOR",
                  "phone": "0913222333"
                }
                """;

        mockMvc.perform(put("/api/customers/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CUSTOMER_404"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ADMIN", "SALES"})
    void updateCustomerStatus_withAllowedRoles_returns200(UserRole role) throws Exception {
        CustomerListItemResponse updated = CustomerListItemResponse.builder()
                .id(1L)
                .customerCode("KH-NT01")
                .name("Nhà thầu Minh Phát")
                .tier(CustomerTier.CONTRACTOR)
                .phone("0913222333")
                .creditLimit(new BigDecimal("300000000"))
                .currentDebt(new BigDecimal("78400000"))
                .paymentTermDays(30)
                .status(CustomerStatus.INACTIVE)
                .build();
        when(customerService.updateCustomerStatus(any(Long.class), any(UpdateCustomerStatusRequest.class)))
                .thenReturn(updated);

        String body = """
                {
                  "status": "INACTIVE",
                  "reason": "Tạm ngưng giao dịch"
                }
                """;

        mockMvc.perform(patch("/api/customers/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));
    }

    @ParameterizedTest
    @EnumSource(value = UserRole.class, names = {"ACCOUNTANT", "DRIVER", "DISPATCHER"})
    void updateCustomerStatus_withForbiddenRoles_returns403(UserRole role) throws Exception {
        String body = """
                {
                  "status": "INACTIVE"
                }
                """;

        mockMvc.perform(patch("/api/customers/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(role)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("AUTH_403_FORBIDDEN"));

        verifyNoInteractions(customerService);
    }

    @Test
    void updateCustomerStatus_withMissingStatus_returns400() throws Exception {
        mockMvc.perform(patch("/api/customers/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.SALES)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_400_VALIDATION"))
                .andExpect(jsonPath("$.fieldErrors.status").exists());

        verifyNoInteractions(customerService);
    }

    @Test
    void updateCustomerStatus_whenSameStatus_returns409() throws Exception {
        when(customerService.updateCustomerStatus(any(Long.class), any(UpdateCustomerStatusRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.CUSTOMER_STATUS_UNCHANGED, "Customer id 1 is already in status 'ACTIVE'"));

        String body = """
                {
                  "status": "ACTIVE"
                }
                """;

        mockMvc.perform(patch("/api/customers/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CUSTOMER_409_STATUS_UNCHANGED"));
    }

    @Test
    void updateCustomerStatus_whenNotFound_returns404() throws Exception {
        when(customerService.updateCustomerStatus(any(Long.class), any(UpdateCustomerStatusRequest.class)))
                .thenThrow(new BusinessException(ErrorCode.CUSTOMER_NOT_FOUND, "Customer not found with id: 999"));

        String body = """
                {
                  "status": "INACTIVE"
                }
                """;

        mockMvc.perform(patch("/api/customers/999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor(UserRole.ADMIN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("CUSTOMER_404"));
    }

    private String tokenFor(UserRole role) {
        String username = role.name().toLowerCase(Locale.ROOT);
        UserAccess access = new UserAccess(1L, username, role.name(), role, UserStatus.ACTIVE, Set.of());
        when(userService.findUserAccess(1L)).thenReturn(Optional.of(access));
        return jwtTokenProvider.generateAccessToken(1L, username, role.name(), role);
    }
}
