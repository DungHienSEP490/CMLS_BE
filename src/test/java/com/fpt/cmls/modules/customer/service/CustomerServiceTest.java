package com.fpt.cmls.modules.customer.service;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.customer.dto.CustomerListItemResponse;
import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
import com.fpt.cmls.modules.customer.repository.CustomerRepository;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    private CustomerRepository customerRepository;

    @InjectMocks
    private CustomerService customerService;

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
                        .isEqualTo(ErrorCode.INVALID_REQUEST));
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
                        .isEqualTo(ErrorCode.INVALID_REQUEST));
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
                        .isEqualTo(ErrorCode.INVALID_REQUEST));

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
                        .isEqualTo(ErrorCode.INVALID_REQUEST));

        verifyNoInteractions(customerRepository);
    }
}
