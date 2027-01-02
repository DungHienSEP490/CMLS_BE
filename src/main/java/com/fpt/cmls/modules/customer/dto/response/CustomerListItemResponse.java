package com.fpt.cmls.modules.customer.dto.response;

import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerListItemResponse {

    private Long id;
    private String customerCode;
    private String name;
    private String companyName;
    private String taxCode;
    private CustomerTier tier;
    private String phone;
    private String email;
    private String contactPerson;
    private String billingAddress;
    private BigDecimal creditLimit;
    private BigDecimal currentDebt;
    private Integer paymentTermDays;
    private CustomerStatus status;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;

    public static CustomerListItemResponse from(Customer customer) {
        return CustomerListItemResponse.builder()
                .id(customer.getId())
                .customerCode(customer.getCustomerCode())
                .name(customer.getName())
                .companyName(customer.getCompanyName())
                .taxCode(customer.getTaxCode())
                .tier(customer.getTier())
                .phone(customer.getPhone())
                .email(customer.getEmail())
                .contactPerson(customer.getContactPerson())
                .billingAddress(customer.getBillingAddress())
                .creditLimit(customer.getCreditLimit())
                .currentDebt(customer.getCurrentDebt() != null ? customer.getCurrentDebt() : BigDecimal.ZERO)
                .paymentTermDays(customer.getPaymentTermDays())
                .status(customer.getStatus())
                .notes(customer.getNotes())
                .createdAt(customer.getCreatedAt())
                .updatedAt(customer.getUpdatedAt())
                .build();
    }
}
