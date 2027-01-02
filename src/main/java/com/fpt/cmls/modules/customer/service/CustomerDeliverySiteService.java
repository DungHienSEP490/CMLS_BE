package com.fpt.cmls.modules.customer.service;

import com.fpt.cmls.modules.customer.dto.request.CreateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteStatusRequest;
import com.fpt.cmls.modules.customer.dto.response.CustomerDeliverySiteResponse;

import java.util.List;

public interface CustomerDeliverySiteService {

    List<CustomerDeliverySiteResponse> getDeliverySites(Long customerId, Boolean isActive);

    CustomerDeliverySiteResponse getDeliverySite(Long customerId, Long siteId);

    CustomerDeliverySiteResponse createDeliverySite(Long customerId, CreateCustomerDeliverySiteRequest request);

    CustomerDeliverySiteResponse updateDeliverySite(
            Long customerId,
            Long siteId,
            UpdateCustomerDeliverySiteRequest request);

    CustomerDeliverySiteResponse setDefaultDeliverySite(Long customerId, Long siteId);

    CustomerDeliverySiteResponse updateDeliverySiteStatus(
            Long customerId,
            Long siteId,
            UpdateCustomerDeliverySiteStatusRequest request);
}
