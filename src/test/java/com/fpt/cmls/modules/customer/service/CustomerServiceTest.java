package com.fpt.cmls.modules.customer.service;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.customer.dto.CreateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.CustomerDetailResponse;
import com.fpt.cmls.modules.customer.dto.CustomerListItemResponse;
import com.fpt.cmls.modules.customer.dto.UpdateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.UpdateCustomerStatusRequest;
import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.customer.model.entity.CustomerDeliverySite;
import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
import com.fpt.cmls.modules.customer.model.enums.RoadAccessType;
import com.fpt.cmls.modules.customer.repository.CustomerDebtSummaryProjection;
import com.fpt.cmls.modules.customer.repository.CustomerDeliverySiteRepository;
import com.fpt.cmls.modules.customer.repository.CustomerRepository;
import com.fpt.cmls.modules.customer.service.impl.CustomerServiceImpl;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.entity.Role;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.repository.AuditLogRepository;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.security.AuthenticatedUser;
import com.fpt.cmls.security.CurrentUserProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private CustomerDeliverySiteRepository customerDeliverySiteRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private CustomerServiceImpl customerService;

    @Test
    @SuppressWarnings("unchecked")
    void getCustomers_shouldReturnMappedPageResponse() {
        Customer customer = Customer.builder()
                .id(1L)
                .customerCode("KH-NT01")
                .name("Nhà thầu Xây dựng Minh Phát")
                .companyName("Công ty TNHH Xây dựng Minh Phát")
                .taxCode("0401999001")
                .tier(CustomerTier.CONTRACTOR)
                .phone("0913222333")
                .email("ketoan@minhphat-xd.vn")
                .contactPerson("Nguyễn Minh Phát")
                .billingAddress("128 Nguyễn Hữu Thọ, Cẩm Lệ, Đà Nẵng")
                .creditLimit(new BigDecimal("300000000"))
                .currentDebt(new BigDecimal("78400000"))
                .paymentTermDays(30)
                .status(CustomerStatus.ACTIVE)
                .createdAt(Instant.parse("2026-12-01T01:00:00Z"))
                .updatedAt(Instant.parse("2026-12-10T01:00:00Z"))
                .build();

        Page<Customer> pageResult = new PageImpl<>(List.of(customer));
        when(customerRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(pageResult);

        PageResponse<CustomerListItemResponse> response = customerService.getCustomers(
                "Minh Phát",
                CustomerTier.CONTRACTOR,
                CustomerStatus.ACTIVE,
                0,
                20,
                "name",
                "asc"
        );

        assertThat(response.getItems()).hasSize(1);
        CustomerListItemResponse item = response.getItems().get(0);
        assertThat(item.getCustomerCode()).isEqualTo("KH-NT01");
        assertThat(item.getTier()).isEqualTo(CustomerTier.CONTRACTOR);
        assertThat(item.getCreditLimit()).isEqualByComparingTo("300000000");
        assertThat(item.getCurrentDebt()).isEqualByComparingTo("78400000");
        assertThat(item.getStatus()).isEqualTo(CustomerStatus.ACTIVE);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(customerRepository).findAll(any(Specification.class), pageableCaptor.capture());
        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isZero();
        assertThat(captured.getPageSize()).isEqualTo(20);
        assertThat(captured.getSort().getOrderFor("name"))
                .isNotNull()
                .extracting(Sort.Order::getDirection)
                .isEqualTo(Sort.Direction.ASC);
    }

    @Test
    void getCustomers_shouldRejectDisallowedSortField() {
        assertThatThrownBy(() -> customerService.getCustomers(
                null,
                null,
                null,
                0,
                20,
                "passwordHash",
                "desc"
        ))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_INVALID_SORT_FIELD));
    }

    @Test
    void getCustomers_shouldRejectInvalidSortDirection() {
        assertThatThrownBy(() -> customerService.getCustomers(
                null,
                null,
                null,
                0,
                20,
                "name",
                "sideways"
        ))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_INVALID_SORT_DIRECTION));
    }

    @Test
    @SuppressWarnings("unchecked")
    void getCustomers_whenNoMatches_shouldReturnEmptyItemsAndZeroTotalElements() {
        Page<Customer> emptyPage = new PageImpl<>(List.of());
        when(customerRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(emptyPage);

        PageResponse<CustomerListItemResponse> response = customerService.getCustomers(
                "khong-ton-tai",
                CustomerTier.RETAIL,
                CustomerStatus.INACTIVE,
                0,
                20,
                "createdAt",
                "desc"
        );

        assertThat(response.getItems()).isEmpty();
        assertThat(response.getTotalElements()).isZero();
    }

    @Test
    void getCustomers_whenInvalidSortBy_shouldNotCallRepository() {
        assertThatThrownBy(() -> customerService.getCustomers(
                null,
                null,
                null,
                0,
                20,
                "invalidField",
                "desc"
        ))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_INVALID_SORT_FIELD));

        verifyNoInteractions(customerRepository);
    }

    @Test
    void getCustomers_whenInvalidSortDir_shouldNotCallRepository() {
        assertThatThrownBy(() -> customerService.getCustomers(
                null,
                null,
                null,
                0,
                20,
                "name",
                "up"
        ))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_INVALID_SORT_DIRECTION));

        verifyNoInteractions(customerRepository);
    }

    @Test
    void getCustomerDetail_shouldReturnProfileSitesAndDebtSummary() {
        Customer customer = Customer.builder()
                .id(1L)
                .customerCode("KH-NT01")
                .name("Nhà thầu Xây dựng Minh Phát")
                .companyName("Công ty TNHH Xây dựng Minh Phát")
                .taxCode("0401999001")
                .tier(CustomerTier.CONTRACTOR)
                .phone("0913222333")
                .creditLimit(new BigDecimal("300000000"))
                .currentDebt(new BigDecimal("78400000"))
                .paymentTermDays(30)
                .status(CustomerStatus.ACTIVE)
                .createdAt(Instant.parse("2026-12-01T01:00:00Z"))
                .updatedAt(Instant.parse("2026-12-10T01:00:00Z"))
                .build();

        CustomerDeliverySite site = CustomerDeliverySite.builder()
                .id(10L)
                .customer(customer)
                .siteName("Công trình Khu đô thị Nam Hòa Xuân")
                .address("Lô B2-15 Đường Minh Mạng")
                .ward("Hòa Quý")
                .district("Ngũ Hành Sơn")
                .province("Đà Nẵng")
                .contactName("Anh Sơn")
                .contactPhone("0935111222")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(true)
                .isActive(true)
                .build();

        CustomerDebtSummaryProjection debtProjection = mock(CustomerDebtSummaryProjection.class);
        Instant lastPaymentDate = Instant.parse("2026-12-16T03:20:00Z");
        when(debtProjection.getCurrentDebt()).thenReturn(new BigDecimal("78400000"));
        when(debtProjection.getPendingCodHandoverAmount()).thenReturn(BigDecimal.ZERO);
        when(debtProjection.getOpenOrdersUndeliveredAmount()).thenReturn(new BigDecimal("10000000"));
        when(debtProjection.getTotalCreditExposure()).thenReturn(new BigDecimal("88400000"));
        when(debtProjection.getCreditUtilizationPct()).thenReturn(new BigDecimal("29.47"));
        when(debtProjection.getCreditRiskStatus()).thenReturn("NORMAL");
        when(debtProjection.getOverdueAmount()).thenReturn(BigDecimal.ZERO);
        when(debtProjection.getMaxOverdueDays()).thenReturn(0);
        when(debtProjection.getIsOverdue()).thenReturn(false);
        when(debtProjection.getLastPaymentDate()).thenReturn(lastPaymentDate);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerDeliverySiteRepository.findByCustomerIdOrderByIsDefaultDescIsActiveDescIdAsc(1L))
                .thenReturn(List.of(site));
        when(customerRepository.findDebtSummaryByCustomerId(1L))
                .thenReturn(Optional.of(debtProjection));

        CustomerDetailResponse detail = customerService.getCustomerDetail(1L);

        assertThat(detail.getId()).isEqualTo(1L);
        assertThat(detail.getCustomerCode()).isEqualTo("KH-NT01");
        assertThat(detail.getDeliverySites()).hasSize(1);
        assertThat(detail.getDeliverySites().get(0).getSiteName()).isEqualTo("Công trình Khu đô thị Nam Hòa Xuân");
        assertThat(detail.getDeliverySites().get(0).getRoadAccessType()).isEqualTo(RoadAccessType.LARGE_TRUCK);
        assertThat(detail.getDebtSummary().getCurrentDebt()).isEqualByComparingTo("78400000");
        assertThat(detail.getDebtSummary().getTotalCreditExposure()).isEqualByComparingTo("88400000");
        assertThat(detail.getDebtSummary().getCreditRiskStatus()).isEqualTo("NORMAL");
        assertThat(detail.getDebtSummary().getLastPaymentDate()).isEqualTo(lastPaymentDate);
    }

    @Test
    void getCustomerDetail_whenNoSitesAndNoDebtViewRow_shouldReturnEmptySitesAndFallbackDebtSummary() {
        Customer customer = Customer.builder()
                .id(3L)
                .customerCode("KH-KL01")
                .name("Anh Nguyễn Văn Hùng")
                .tier(CustomerTier.RETAIL)
                .phone("0905777888")
                .creditLimit(BigDecimal.ZERO)
                .currentDebt(BigDecimal.ZERO)
                .paymentTermDays(0)
                .status(CustomerStatus.ACTIVE)
                .build();

        when(customerRepository.findById(3L)).thenReturn(Optional.of(customer));
        when(customerDeliverySiteRepository.findByCustomerIdOrderByIsDefaultDescIsActiveDescIdAsc(3L))
                .thenReturn(List.of());
        when(customerRepository.findDebtSummaryByCustomerId(3L))
                .thenReturn(Optional.empty());

        CustomerDetailResponse detail = customerService.getCustomerDetail(3L);

        assertThat(detail.getDeliverySites()).isEmpty();
        assertThat(detail.getDebtSummary().getCurrentDebt()).isEqualByComparingTo("0");
        assertThat(detail.getDebtSummary().getPendingCodHandoverAmount()).isEqualByComparingTo("0");
        assertThat(detail.getDebtSummary().getOpenOrdersUndeliveredAmount()).isEqualByComparingTo("0");
        assertThat(detail.getDebtSummary().getCreditRiskStatus()).isEqualTo("NORMAL");
        assertThat(detail.getDebtSummary().getIsOverdue()).isFalse();
    }

    @Test
    void getCustomerDetail_whenCustomerNotFound_shouldThrowResourceNotFoundAndNotQueryRelatedData() {
        when(customerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.getCustomerDetail(999L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_NOT_FOUND));

        verifyNoInteractions(customerDeliverySiteRepository);
    }

    @Test
    void createCustomer_shouldNormalizeFieldsAndPersistWithActiveStatus() {
        CreateCustomerRequest request = CreateCustomerRequest.builder()
                .customerCode(" kh-nt02 ")
                .name("  Nhà thầu Hải Vân  ")
                .companyName("  Công ty CP Hải Vân  ")
                .taxCode(" 0402104589 ")
                .tier(CustomerTier.CONTRACTOR)
                .phone(" 0905123456 ")
                .email(" muahang@haivan.vn ")
                .contactPerson(" Lê Quốc Bảo ")
                .billingAddress(" 212 Điện Biên Phủ, Đà Nẵng ")
                .creditLimit(new BigDecimal("300000000"))
                .build();

        User actor = User.builder().id(2L).username("sales01")
                .role(Role.builder().code(UserRole.SALES).name("Sales").build()).build();
        AuthenticatedUser authUser = AuthenticatedUser.fromJwtClaims(2L, "sales01", "Sales 01", UserRole.SALES);

        when(customerRepository.existsByCustomerCodeIgnoreCase("KH-NT02")).thenReturn(false);
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(authUser));
        when(userRepository.getReferenceById(2L)).thenReturn(actor);
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> {
            Customer entity = invocation.getArgument(0);
            entity.setId(10L);
            return entity;
        });

        CustomerListItemResponse response = customerService.createCustomer(request);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getCustomerCode()).isEqualTo("KH-NT02");
        assertThat(response.getName()).isEqualTo("Nhà thầu Hải Vân");
        assertThat(response.getCompanyName()).isEqualTo("Công ty CP Hải Vân");
        assertThat(response.getTier()).isEqualTo(CustomerTier.CONTRACTOR);
        assertThat(response.getCreditLimit()).isEqualByComparingTo("300000000");
        assertThat(response.getCurrentDebt()).isEqualByComparingTo("0");
        assertThat(response.getPaymentTermDays()).isEqualTo(30);
        assertThat(response.getStatus()).isEqualTo(CustomerStatus.ACTIVE);

        ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).save(captor.capture());
        assertThat(captor.getValue().getCreatedBy()).isEqualTo(actor);
        assertThat(captor.getValue().getUpdatedBy()).isEqualTo(actor);
    }

    @Test
    void createCustomer_forRetailWithoutCreditOrTerm_shouldDefaultToZero() {
        CreateCustomerRequest request = CreateCustomerRequest.builder()
                .customerCode("KH-KL09")
                .name("Anh Lê Văn Tám")
                .tier(CustomerTier.RETAIL)
                .phone("0905999888")
                .build();

        when(customerRepository.existsByCustomerCodeIgnoreCase("KH-KL09")).thenReturn(false);
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerListItemResponse response = customerService.createCustomer(request);

        assertThat(response.getCreditLimit()).isEqualByComparingTo("0");
        assertThat(response.getPaymentTermDays()).isZero();
        assertThat(response.getCurrentDebt()).isEqualByComparingTo("0");
        assertThat(response.getStatus()).isEqualTo(CustomerStatus.ACTIVE);
    }

    @Test
    void createCustomer_whenDuplicateCode_shouldThrowConflictAndNotSave() {
        CreateCustomerRequest request = CreateCustomerRequest.builder()
                .customerCode("kh-nt01")
                .name("Trùng mã")
                .tier(CustomerTier.CONTRACTOR)
                .phone("0913222333")
                .build();

        when(customerRepository.existsByCustomerCodeIgnoreCase("KH-NT01")).thenReturn(true);

        assertThatThrownBy(() -> customerService.createCustomer(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_CODE_DUPLICATE));

        verify(customerRepository, never()).save(any());
    }

    @Test
    void updateCustomer_shouldUpdateProfileAndPreserveCodeDebtLimitAndStatus() {
        Customer existing = Customer.builder()
                .id(1L)
                .customerCode("KH-NT01")
                .name("Tên cũ")
                .tier(CustomerTier.CONTRACTOR)
                .phone("0913000000")
                .creditLimit(new BigDecimal("300000000"))
                .currentDebt(new BigDecimal("78400000"))
                .paymentTermDays(30)
                .status(CustomerStatus.ACTIVE)
                .build();

        UpdateCustomerRequest request = UpdateCustomerRequest.builder()
                .name("  Nhà thầu Minh Phát Mới  ")
                .companyName("  Công ty TNHH Minh Phát  ")
                .taxCode(" 0401999001 ")
                .tier(CustomerTier.AGENT)
                .phone(" 0913222333 ")
                .email(" ketoan@minhphat.vn ")
                .contactPerson(" Nguyễn Minh Phát ")
                .billingAddress(" 128 Nguyễn Hữu Thọ, Đà Nẵng ")
                .paymentTermDays(45)
                .notes("  Cập nhật thông tin  ")
                .build();

        User actor = User.builder().id(2L).username("sales01")
                .role(Role.builder().code(UserRole.SALES).name("Sales").build()).build();
        AuthenticatedUser authUser = AuthenticatedUser.fromJwtClaims(2L, "sales01", "Sales 01", UserRole.SALES);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(authUser));
        when(userRepository.getReferenceById(2L)).thenReturn(actor);
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerListItemResponse response = customerService.updateCustomer(1L, request);

        assertThat(response.getCustomerCode()).isEqualTo("KH-NT01");
        assertThat(response.getName()).isEqualTo("Nhà thầu Minh Phát Mới");
        assertThat(response.getCompanyName()).isEqualTo("Công ty TNHH Minh Phát");
        assertThat(response.getTier()).isEqualTo(CustomerTier.AGENT);
        assertThat(response.getPhone()).isEqualTo("0913222333");
        assertThat(response.getPaymentTermDays()).isEqualTo(45);
        assertThat(response.getCreditLimit()).isEqualByComparingTo("300000000");
        assertThat(response.getCurrentDebt()).isEqualByComparingTo("78400000");
        assertThat(response.getStatus()).isEqualTo(CustomerStatus.ACTIVE);
        assertThat(existing.getUpdatedBy()).isEqualTo(actor);
    }

    @Test
    void updateCustomer_whenNotFound_shouldThrowResourceNotFoundAndNotSave() {
        UpdateCustomerRequest request = UpdateCustomerRequest.builder()
                .name("Tên mới")
                .tier(CustomerTier.RETAIL)
                .phone("0905111222")
                .build();

        when(customerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.updateCustomer(999L, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_NOT_FOUND));

        verify(customerRepository, never()).save(any());
    }

    @Test
    void updateCustomerStatus_deactivateActiveCustomer_shouldUpdateStatusAndWriteAuditLog() {
        Customer existing = Customer.builder()
                .id(1L)
                .customerCode("KH-NT01")
                .name("Nhà thầu Minh Phát")
                .tier(CustomerTier.CONTRACTOR)
                .phone("0913222333")
                .status(CustomerStatus.ACTIVE)
                .build();

        UpdateCustomerStatusRequest request = UpdateCustomerStatusRequest.builder()
                .status(CustomerStatus.INACTIVE)
                .reason("  Tạm ngưng hợp tác  ")
                .build();

        User actor = User.builder().id(1L).username("admin")
                .role(Role.builder().code(UserRole.ADMIN).name("Admin").build()).build();
        AuthenticatedUser authUser = AuthenticatedUser.fromJwtClaims(1L, "admin", "Admin", UserRole.ADMIN);

        when(customerRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(authUser));
        when(userRepository.getReferenceById(1L)).thenReturn(actor);
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerListItemResponse response = customerService.updateCustomerStatus(1L, request);

        assertThat(response.getStatus()).isEqualTo(CustomerStatus.INACTIVE);
        assertThat(existing.getUpdatedBy()).isEqualTo(actor);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog savedLog = auditCaptor.getValue();
        assertThat(savedLog.getModule()).isEqualTo(AuditModule.CUSTOMER);
        assertThat(savedLog.getAction()).isEqualTo("DEACTIVATE_CUSTOMER");
        assertThat(savedLog.getEntityId()).isEqualTo(1L);
        assertThat(savedLog.getOldValues()).containsEntry("status", "ACTIVE");
        assertThat(savedLog.getNewValues()).containsEntry("status", "INACTIVE");
        assertThat(savedLog.getReason()).isEqualTo("Tạm ngưng hợp tác");
    }

    @Test
    void updateCustomerStatus_reactivateInactiveCustomer_shouldUpdateStatusAndWriteAuditLog() {
        Customer existing = Customer.builder()
                .id(2L)
                .customerCode("KH-DL03")
                .name("Cửa hàng VLXD Sơn Trà")
                .tier(CustomerTier.AGENT)
                .phone("0906222444")
                .status(CustomerStatus.INACTIVE)
                .build();

        UpdateCustomerStatusRequest request = UpdateCustomerStatusRequest.builder()
                .status(CustomerStatus.ACTIVE)
                .reason("Ký lại hợp đồng mới")
                .build();

        when(customerRepository.findById(2L)).thenReturn(Optional.of(existing));
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.empty());
        when(customerRepository.save(any(Customer.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CustomerListItemResponse response = customerService.updateCustomerStatus(2L, request);

        assertThat(response.getStatus()).isEqualTo(CustomerStatus.ACTIVE);

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        assertThat(auditCaptor.getValue().getAction()).isEqualTo("REACTIVATE_CUSTOMER");
        assertThat(auditCaptor.getValue().getOldValues()).containsEntry("status", "INACTIVE");
        assertThat(auditCaptor.getValue().getNewValues()).containsEntry("status", "ACTIVE");
    }

    @Test
    void updateCustomerStatus_whenAlreadySameStatus_shouldThrowInvalidStateAndNotSave() {
        Customer existing = Customer.builder()
                .id(1L)
                .status(CustomerStatus.ACTIVE)
                .build();

        UpdateCustomerStatusRequest request = UpdateCustomerStatusRequest.builder()
                .status(CustomerStatus.ACTIVE)
                .build();

        when(customerRepository.findById(1L)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> customerService.updateCustomerStatus(1L, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_STATUS_UNCHANGED));

        verify(customerRepository, never()).save(any());
        verifyNoInteractions(auditLogRepository);
    }

    @Test
    void updateCustomerStatus_whenNotFound_shouldThrowResourceNotFound() {
        UpdateCustomerStatusRequest request = UpdateCustomerStatusRequest.builder()
                .status(CustomerStatus.INACTIVE)
                .build();

        when(customerRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> customerService.updateCustomerStatus(999L, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_NOT_FOUND));

        verify(customerRepository, never()).save(any());
        verifyNoInteractions(auditLogRepository);
    }
}
