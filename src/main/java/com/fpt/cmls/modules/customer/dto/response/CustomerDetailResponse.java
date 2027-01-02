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
import java.util.List;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerDetailResponse {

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
    private List<CustomerDeliverySiteResponse> deliverySites;
    private CustomerDebtSummaryResponse debtSummary;

    public static CustomerDetailResponse from(
            Customer customer,
            List<CustomerDeliverySiteResponse> deliverySites,
            CustomerDebtSummaryResponse debtSummary
    ) {
        return CustomerDetailResponse.builder()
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
                .currentDebt(customer.getCurrentDebt())
                .paymentTermDays(customer.getPaymentTermDays())
                .status(customer.getStatus())
                .notes(customer.getNotes())
                .createdAt(customer.getCreatedAt())
                .updatedAt(customer.getUpdatedAt())
                .deliverySites(deliverySites)
                .debtSummary(debtSummary)
                .build();
    }
}
