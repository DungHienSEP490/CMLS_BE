package com.fpt.cmls.modules.customer.service;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.modules.customer.dto.CreateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.CustomerDetailResponse;
import com.fpt.cmls.modules.customer.dto.CustomerListItemResponse;
import com.fpt.cmls.modules.customer.dto.UpdateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.UpdateCustomerStatusRequest;
import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;

public interface CustomerService {

    CustomerListItemResponse createCustomer(CreateCustomerRequest request);

    CustomerListItemResponse updateCustomerStatus(Long customerId, UpdateCustomerStatusRequest request);

    CustomerListItemResponse updateCustomer(Long customerId, UpdateCustomerRequest request);

    CustomerDetailResponse getCustomerDetail(Long customerId);

    PageResponse<CustomerListItemResponse> getCustomers(
            String search,
            CustomerTier tier,
            CustomerStatus status,
            int page,
            int size,
            String sortBy,
            String sortDir);
}
