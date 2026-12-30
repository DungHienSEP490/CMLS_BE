package com.fpt.cmls.modules.customer.service;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.customer.dto.request.CreateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteStatusRequest;
import com.fpt.cmls.modules.customer.dto.response.CustomerDeliverySiteResponse;
import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.customer.model.entity.CustomerDeliverySite;
import com.fpt.cmls.modules.customer.model.enums.RoadAccessType;
import com.fpt.cmls.modules.customer.repository.CustomerDeliverySiteRepository;
import com.fpt.cmls.modules.customer.repository.CustomerRepository;
import com.fpt.cmls.modules.customer.service.impl.CustomerDeliverySiteServiceImpl;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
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
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerDeliverySiteServiceTest {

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
    private CustomerDeliverySiteServiceImpl deliverySiteService;

    @Test
    void getDeliverySites_withoutFilter_shouldReturnOrderedSites() {
        CustomerDeliverySite defaultSite = CustomerDeliverySite.builder()
                .id(10L)
                .siteName("Site A")
                .address("123 Main St")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(true)
                .isActive(true)
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByCustomerIdOrderByIsDefaultDescIsActiveDescIdAsc(1L))
                .thenReturn(List.of(defaultSite));

        List<CustomerDeliverySiteResponse> result = deliverySiteService.getDeliverySites(1L, null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getSiteName()).isEqualTo("Site A");
        assertThat(result.get(0).getRoadAccessType()).isEqualTo(RoadAccessType.LARGE_TRUCK);
        verify(customerDeliverySiteRepository).findByCustomerIdOrderByIsDefaultDescIsActiveDescIdAsc(1L);
    }

    @Test
    void getDeliverySites_withActiveFilter_shouldFilterByIsActive() {
        CustomerDeliverySite alleySite = CustomerDeliverySite.builder()
                .id(11L)
                .siteName("Alley Site")
                .address("K124/18 Au Co")
                .roadAccessType(RoadAccessType.SMALL_TRUCK_ALLEY)
                .isDefault(false)
                .isActive(true)
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByCustomerIdAndIsActiveOrderByIsDefaultDescIdAsc(1L, true))
                .thenReturn(List.of(alleySite));

        List<CustomerDeliverySiteResponse> result = deliverySiteService.getDeliverySites(1L, true);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getRoadAccessType()).isEqualTo(RoadAccessType.SMALL_TRUCK_ALLEY);
        verify(customerDeliverySiteRepository).findByCustomerIdAndIsActiveOrderByIsDefaultDescIdAsc(1L, true);
    }

    @Test
    void getDeliverySites_whenCustomerNotFound_shouldThrowCustomerNotFound() {
        when(customerRepository.existsById(999L)).thenReturn(false);

        assertThatThrownBy(() -> deliverySiteService.getDeliverySites(999L, null))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.CUSTOMER_NOT_FOUND));

        verifyNoInteractions(customerDeliverySiteRepository);
    }

    @Test
    void getDeliverySite_whenSiteBelongsToCustomer_shouldReturnSite() {
        CustomerDeliverySite site = CustomerDeliverySite.builder()
                .id(10L)
                .siteName("Site A")
                .address("123 Main St")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(true)
                .isActive(true)
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(site));

        CustomerDeliverySiteResponse response = deliverySiteService.getDeliverySite(1L, 10L);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getSiteName()).isEqualTo("Site A");
    }

    @Test
    void getDeliverySite_whenSiteNotFound_shouldThrowDeliverySiteNotFound() {
        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByIdAndCustomerId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> deliverySiteService.getDeliverySite(1L, 99L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.DELIVERY_SITE_NOT_FOUND));
    }

    @Test
    void createDeliverySite_withDefaultTrue_shouldClearExistingDefaultFirstAndSave() {
        Customer customer = Customer.builder().id(1L).customerCode("KH-NT01").build();
        CustomerDeliverySite oldDefault = CustomerDeliverySite.builder()
                .id(5L)
                .customer(customer)
                .siteName("Old Default")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(true)
                .isActive(true)
                .build();

        CreateCustomerDeliverySiteRequest request = CreateCustomerDeliverySiteRequest.builder()
                .siteName("  Alley Construction Site  ")
                .address("  K124/18 Au Co Alley  ")
                .ward("  Hoa Khanh Bac  ")
                .district("  Lien Chieu  ")
                .province("  Da Nang  ")
                .contactName("  Mr. Tuan  ")
                .contactPhone(" 0905888999 ")
                .roadAccessType(RoadAccessType.SMALL_TRUCK_ALLEY)
                .isDefault(true)
                .notes("  Narrow alley, small dump truck only  ")
                .build();

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerDeliverySiteRepository.findByCustomerIdAndIsDefaultTrue(1L)).thenReturn(List.of(oldDefault));
        when(customerDeliverySiteRepository.save(any(CustomerDeliverySite.class))).thenAnswer(invocation -> {
            CustomerDeliverySite saved = invocation.getArgument(0);
            saved.setId(20L);
            return saved;
        });

        CustomerDeliverySiteResponse response = deliverySiteService.createDeliverySite(1L, request);

        assertThat(response.getId()).isEqualTo(20L);
        assertThat(response.getSiteName()).isEqualTo("Alley Construction Site");
        assertThat(response.getAddress()).isEqualTo("K124/18 Au Co Alley");
        assertThat(response.getRoadAccessType()).isEqualTo(RoadAccessType.SMALL_TRUCK_ALLEY);
        assertThat(response.getIsDefault()).isTrue();
        assertThat(response.getIsActive()).isTrue();
        assertThat(oldDefault.getIsDefault()).isFalse();

        InOrder order = inOrder(customerDeliverySiteRepository);
        order.verify(customerDeliverySiteRepository).saveAndFlush(oldDefault);
        order.verify(customerDeliverySiteRepository).save(any(CustomerDeliverySite.class));
    }

    @Test
    void createDeliverySite_withoutIsDefault_shouldDefaultToFalseAndActiveTrue() {
        Customer customer = Customer.builder().id(1L).build();
        CreateCustomerDeliverySiteRequest request = CreateCustomerDeliverySiteRequest.builder()
                .siteName("Warehouse B")
                .address("12 Dien Bien Phu")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .build();

        when(customerRepository.findById(1L)).thenReturn(Optional.of(customer));
        when(customerDeliverySiteRepository.save(any(CustomerDeliverySite.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerDeliverySiteResponse response = deliverySiteService.createDeliverySite(1L, request);

        assertThat(response.getIsDefault()).isFalse();
        assertThat(response.getIsActive()).isTrue();
        verify(customerDeliverySiteRepository, never()).findByCustomerIdAndIsDefaultTrue(any());
    }

    @Test
    void updateDeliverySite_shouldUpdateFieldsAndPromoteToDefaultWhenActive() {
        Customer customer = Customer.builder().id(1L).build();
        CustomerDeliverySite oldDefault = CustomerDeliverySite.builder()
                .id(5L)
                .customer(customer)
                .isDefault(true)
                .isActive(true)
                .build();
        CustomerDeliverySite targetSite = CustomerDeliverySite.builder()
                .id(10L)
                .customer(customer)
                .siteName("Old Name")
                .address("Old Address")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(false)
                .isActive(true)
                .build();

        UpdateCustomerDeliverySiteRequest request = UpdateCustomerDeliverySiteRequest.builder()
                .siteName("  Updated Site  ")
                .address("  K88 Nguyen Luong Bang  ")
                .roadAccessType(RoadAccessType.SMALL_TRUCK_ALLEY)
                .isDefault(true)
                .notes("  Small truck only  ")
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(targetSite));
        when(customerDeliverySiteRepository.findByCustomerIdAndIsDefaultTrue(1L)).thenReturn(List.of(oldDefault));
        when(customerDeliverySiteRepository.save(any(CustomerDeliverySite.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerDeliverySiteResponse response = deliverySiteService.updateDeliverySite(1L, 10L, request);

        assertThat(response.getSiteName()).isEqualTo("Updated Site");
        assertThat(response.getAddress()).isEqualTo("K88 Nguyen Luong Bang");
        assertThat(response.getRoadAccessType()).isEqualTo(RoadAccessType.SMALL_TRUCK_ALLEY);
        assertThat(response.getIsDefault()).isTrue();
        assertThat(oldDefault.getIsDefault()).isFalse();
        verify(customerDeliverySiteRepository).saveAndFlush(oldDefault);
    }

    @Test
    void updateDeliverySite_whenSettingInactiveSiteAsDefault_shouldThrowConflict() {
        CustomerDeliverySite inactiveSite = CustomerDeliverySite.builder()
                .id(10L)
                .isDefault(false)
                .isActive(false)
                .build();

        UpdateCustomerDeliverySiteRequest request = UpdateCustomerDeliverySiteRequest.builder()
                .siteName("Inactive Site")
                .address("123 Main St")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(true)
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(inactiveSite));

        assertThatThrownBy(() -> deliverySiteService.updateDeliverySite(1L, 10L, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.DELIVERY_SITE_INACTIVE_DEFAULT));

        verify(customerDeliverySiteRepository, never()).save(any());
    }

    @Test
    void setDefaultDeliverySite_whenActive_shouldClearOldDefaultAndSetNewDefault() {
        CustomerDeliverySite oldDefault = CustomerDeliverySite.builder()
                .id(5L)
                .isDefault(true)
                .isActive(true)
                .build();
        CustomerDeliverySite targetSite = CustomerDeliverySite.builder()
                .id(10L)
                .siteName("New Default")
                .address("456 Tran Phu")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(false)
                .isActive(true)
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(targetSite));
        when(customerDeliverySiteRepository.findByCustomerIdAndIsDefaultTrue(1L)).thenReturn(List.of(oldDefault));
        when(customerDeliverySiteRepository.save(any(CustomerDeliverySite.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerDeliverySiteResponse response = deliverySiteService.setDefaultDeliverySite(1L, 10L);

        assertThat(response.getIsDefault()).isTrue();
        assertThat(oldDefault.getIsDefault()).isFalse();
        verify(customerDeliverySiteRepository).saveAndFlush(oldDefault);
        verify(customerDeliverySiteRepository).save(targetSite);
    }

    @Test
    void setDefaultDeliverySite_whenAlreadyDefault_shouldBeIdempotent() {
        CustomerDeliverySite alreadyDefault = CustomerDeliverySite.builder()
                .id(10L)
                .siteName("Already Default")
                .address("456 Tran Phu")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(true)
                .isActive(true)
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(alreadyDefault));

        CustomerDeliverySiteResponse response = deliverySiteService.setDefaultDeliverySite(1L, 10L);

        assertThat(response.getIsDefault()).isTrue();
        verify(customerDeliverySiteRepository, never()).save(any());
        verify(customerDeliverySiteRepository, never()).saveAndFlush(any());
    }

    @Test
    void setDefaultDeliverySite_whenInactive_shouldThrowConflict() {
        CustomerDeliverySite inactiveSite = CustomerDeliverySite.builder()
                .id(10L)
                .isDefault(false)
                .isActive(false)
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(inactiveSite));

        assertThatThrownBy(() -> deliverySiteService.setDefaultDeliverySite(1L, 10L))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.DELIVERY_SITE_INACTIVE_DEFAULT));
    }

    @Test
    void updateDeliverySiteStatus_deactivateDefaultSite_shouldClearDefaultAndWriteAuditLog() {
        CustomerDeliverySite activeDefaultSite = CustomerDeliverySite.builder()
                .id(10L)
                .siteName("Completed Site")
                .address("789 Le Duan")
                .roadAccessType(RoadAccessType.LARGE_TRUCK)
                .isDefault(true)
                .isActive(true)
                .build();

        UpdateCustomerDeliverySiteStatusRequest request = UpdateCustomerDeliverySiteStatusRequest.builder()
                .isActive(false)
                .reason("  Project completed  ")
                .build();

        User actor = User.builder().id(2L).username("sales01").build();
        AuthenticatedUser authUser = AuthenticatedUser.fromJwtClaims(2L, "sales01", "Sales 01", UserRole.SALES);

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(activeDefaultSite));
        when(customerDeliverySiteRepository.save(any(CustomerDeliverySite.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(authUser));
        when(userRepository.getReferenceById(2L)).thenReturn(actor);

        CustomerDeliverySiteResponse response = deliverySiteService.updateDeliverySiteStatus(1L, 10L, request);

        assertThat(response.getIsActive()).isFalse();
        assertThat(response.getIsDefault()).isFalse();

        ArgumentCaptor<AuditLog> auditCaptor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(auditCaptor.capture());
        AuditLog savedLog = auditCaptor.getValue();
        assertThat(savedLog.getModule()).isEqualTo(AuditModule.CUSTOMER);
        assertThat(savedLog.getAction()).isEqualTo("DEACTIVATE_DELIVERY_SITE");
        assertThat(savedLog.getEntityType()).isEqualTo("CustomerDeliverySite");
        assertThat(savedLog.getEntityId()).isEqualTo(10L);
        assertThat(savedLog.getOldValues()).containsEntry("isActive", true).containsEntry("isDefault", true);
        assertThat(savedLog.getNewValues()).containsEntry("isActive", false).containsEntry("isDefault", false);
        assertThat(savedLog.getReason()).isEqualTo("Project completed");
    }

    @Test
    void updateDeliverySiteStatus_whenUnchanged_shouldThrowConflictAndNotSave() {
        CustomerDeliverySite activeSite = CustomerDeliverySite.builder()
                .id(10L)
                .isActive(true)
                .build();

        UpdateCustomerDeliverySiteStatusRequest request = UpdateCustomerDeliverySiteStatusRequest.builder()
                .isActive(true)
                .build();

        when(customerRepository.existsById(1L)).thenReturn(true);
        when(customerDeliverySiteRepository.findByIdAndCustomerId(10L, 1L)).thenReturn(Optional.of(activeSite));

        assertThatThrownBy(() -> deliverySiteService.updateDeliverySiteStatus(1L, 10L, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> assertThat(((BusinessException) ex).getErrorCode())
                        .isEqualTo(ErrorCode.DELIVERY_SITE_STATUS_UNCHANGED));

        verify(customerDeliverySiteRepository, never()).save(any());
        verifyNoInteractions(auditLogRepository);
    }
}
