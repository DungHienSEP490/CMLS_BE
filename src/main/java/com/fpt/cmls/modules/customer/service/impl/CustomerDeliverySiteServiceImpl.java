package com.fpt.cmls.modules.customer.service.impl;

import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.customer.dto.request.CreateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteStatusRequest;
import com.fpt.cmls.modules.customer.dto.response.CustomerDeliverySiteResponse;
import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.customer.model.entity.CustomerDeliverySite;
import com.fpt.cmls.modules.customer.repository.CustomerDeliverySiteRepository;
import com.fpt.cmls.modules.customer.repository.CustomerRepository;
import com.fpt.cmls.modules.customer.service.CustomerDeliverySiteService;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.repository.AuditLogRepository;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class CustomerDeliverySiteServiceImpl implements CustomerDeliverySiteService {

    private final CustomerRepository customerRepository;
    private final CustomerDeliverySiteRepository customerDeliverySiteRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Transactional(readOnly = true)
    public List<CustomerDeliverySiteResponse> getDeliverySites(Long customerId, Boolean isActive) {
        ensureCustomerExists(customerId);

        List<CustomerDeliverySite> sites = isActive == null
                ? customerDeliverySiteRepository.findByCustomerIdOrderByIsDefaultDescIsActiveDescIdAsc(customerId)
                : customerDeliverySiteRepository.findByCustomerIdAndIsActiveOrderByIsDefaultDescIdAsc(
                        customerId, isActive);

        return sites.stream()
                .map(CustomerDeliverySiteResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerDeliverySiteResponse getDeliverySite(Long customerId, Long siteId) {
        ensureCustomerExists(customerId);
        CustomerDeliverySite site = findSiteForCustomer(customerId, siteId);
        return CustomerDeliverySiteResponse.from(site);
    }

    @Override
    @Transactional
    public CustomerDeliverySiteResponse createDeliverySite(
            Long customerId,
            CreateCustomerDeliverySiteRequest request) {
        Customer customer = findCustomer(customerId);

        boolean setAsDefault = Boolean.TRUE.equals(request.getIsDefault());
        if (setAsDefault) {
            clearOtherDefaultSites(customerId, null);
        }

        CustomerDeliverySite site = CustomerDeliverySite.builder()
                .customer(customer)
                .siteName(request.getSiteName().trim())
                .address(request.getAddress().trim())
                .ward(trimToNull(request.getWard()))
                .district(trimToNull(request.getDistrict()))
                .province(trimToNull(request.getProvince()))
                .contactName(trimToNull(request.getContactName()))
                .contactPhone(trimToNull(request.getContactPhone()))
                .roadAccessType(request.getRoadAccessType())
                .isDefault(setAsDefault)
                .isActive(true)
                .notes(trimToNull(request.getNotes()))
                .build();

        CustomerDeliverySite saved = customerDeliverySiteRepository.save(site);
        return CustomerDeliverySiteResponse.from(saved);
    }

    @Override
    @Transactional
    public CustomerDeliverySiteResponse updateDeliverySite(
            Long customerId,
            Long siteId,
            UpdateCustomerDeliverySiteRequest request) {
        ensureCustomerExists(customerId);
        CustomerDeliverySite site = findSiteForCustomer(customerId, siteId);

        if (Boolean.TRUE.equals(request.getIsDefault())) {
            if (!Boolean.TRUE.equals(site.getIsActive())) {
                throw new BusinessException(
                        ErrorCode.DELIVERY_SITE_INACTIVE_DEFAULT,
                        String.format(
                                "Cannot set inactive delivery site id %d as default for customer id %d",
                                siteId,
                                customerId));
            }
            if (!Boolean.TRUE.equals(site.getIsDefault())) {
                clearOtherDefaultSites(customerId, siteId);
            }
            site.setIsDefault(true);
        } else if (Boolean.FALSE.equals(request.getIsDefault())) {
            site.setIsDefault(false);
        }

        site.setSiteName(request.getSiteName().trim());
        site.setAddress(request.getAddress().trim());
        site.setWard(trimToNull(request.getWard()));
        site.setDistrict(trimToNull(request.getDistrict()));
        site.setProvince(trimToNull(request.getProvince()));
        site.setContactName(trimToNull(request.getContactName()));
        site.setContactPhone(trimToNull(request.getContactPhone()));
        site.setRoadAccessType(request.getRoadAccessType());
        site.setNotes(trimToNull(request.getNotes()));

        CustomerDeliverySite saved = customerDeliverySiteRepository.save(site);
        return CustomerDeliverySiteResponse.from(saved);
    }

    @Override
    @Transactional
    public CustomerDeliverySiteResponse setDefaultDeliverySite(Long customerId, Long siteId) {
        ensureCustomerExists(customerId);
        CustomerDeliverySite site = findSiteForCustomer(customerId, siteId);

        if (!Boolean.TRUE.equals(site.getIsActive())) {
            throw new BusinessException(
                    ErrorCode.DELIVERY_SITE_INACTIVE_DEFAULT,
                    String.format(
                            "Cannot set inactive delivery site id %d as default for customer id %d",
                            siteId,
                            customerId));
        }

        if (Boolean.TRUE.equals(site.getIsDefault())) {
            return CustomerDeliverySiteResponse.from(site);
        }

        clearOtherDefaultSites(customerId, siteId);
        site.setIsDefault(true);
        CustomerDeliverySite saved = customerDeliverySiteRepository.save(site);
        return CustomerDeliverySiteResponse.from(saved);
    }

    @Override
    @Transactional
    public CustomerDeliverySiteResponse updateDeliverySiteStatus(
            Long customerId,
            Long siteId,
            UpdateCustomerDeliverySiteStatusRequest request) {
        ensureCustomerExists(customerId);
        CustomerDeliverySite site = findSiteForCustomer(customerId, siteId);

        boolean oldActive = Boolean.TRUE.equals(site.getIsActive());
        boolean newActive = Boolean.TRUE.equals(request.getIsActive());
        if (oldActive == newActive) {
            throw new BusinessException(
                    ErrorCode.DELIVERY_SITE_STATUS_UNCHANGED,
                    String.format(
                            "Customer delivery site id %d for customer id %d already has isActive=%s",
                            siteId,
                            customerId,
                            newActive));
        }

        boolean oldDefault = Boolean.TRUE.equals(site.getIsDefault());
        site.setIsActive(newActive);
        if (!newActive && oldDefault) {
            site.setIsDefault(false);
        }

        CustomerDeliverySite saved = customerDeliverySiteRepository.save(site);

        User actor = resolveCurrentActor();
        String action = newActive ? "REACTIVATE_DELIVERY_SITE" : "DEACTIVATE_DELIVERY_SITE";
        auditLogRepository.save(AuditLog.builder()
                .actorUser(actor)
                .module(AuditModule.CUSTOMER)
                .action(action)
                .entityType("CustomerDeliverySite")
                .entityId(saved.getId())
                .oldValues(Map.of("isActive", oldActive, "isDefault", oldDefault))
                .newValues(Map.of("isActive", newActive, "isDefault", Boolean.TRUE.equals(saved.getIsDefault())))
                .reason(trimToNull(request.getReason()))
                .build());

        return CustomerDeliverySiteResponse.from(saved);
    }

    private void ensureCustomerExists(Long customerId) {
        if (!customerRepository.existsById(customerId)) {
            throw new BusinessException(
                    ErrorCode.CUSTOMER_NOT_FOUND,
                    String.format("Customer not found with id: %d", customerId));
        }
    }

    private Customer findCustomer(Long customerId) {
        return customerRepository.findById(customerId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.CUSTOMER_NOT_FOUND,
                        String.format("Customer not found with id: %d", customerId)));
    }

    private CustomerDeliverySite findSiteForCustomer(Long customerId, Long siteId) {
        return customerDeliverySiteRepository.findByIdAndCustomerId(siteId, customerId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.DELIVERY_SITE_NOT_FOUND,
                        String.format(
                                "Customer delivery site not found with id: %d for customer id: %d",
                                siteId,
                                customerId)));
    }

    private void clearOtherDefaultSites(Long customerId, Long excludeSiteId) {
        List<CustomerDeliverySite> currentDefaults = customerDeliverySiteRepository
                .findByCustomerIdAndIsDefaultTrue(customerId);
        for (CustomerDeliverySite existingDefault : currentDefaults) {
            if (!Objects.equals(existingDefault.getId(), excludeSiteId)) {
                existingDefault.setIsDefault(false);
                // Flush before setting the new default so PostgreSQL uq_customer_default_site is never violated
                customerDeliverySiteRepository.saveAndFlush(existingDefault);
            }
        }
    }

    private User resolveCurrentActor() {
        return currentUserProvider.getCurrentUserOptional()
                .map(authUser -> userRepository.getReferenceById(authUser.getUserId()))
                .orElse(null);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
