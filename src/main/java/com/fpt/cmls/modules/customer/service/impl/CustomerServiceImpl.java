package com.fpt.cmls.modules.customer.service.impl;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.customer.dto.CreateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.CustomerDebtSummaryResponse;
import com.fpt.cmls.modules.customer.dto.CustomerDeliverySiteResponse;
import com.fpt.cmls.modules.customer.dto.CustomerDetailResponse;
import com.fpt.cmls.modules.customer.dto.CustomerListItemResponse;
import com.fpt.cmls.modules.customer.dto.UpdateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.UpdateCustomerStatusRequest;
import com.fpt.cmls.modules.customer.model.entity.Customer;
import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
import com.fpt.cmls.modules.customer.repository.CustomerDeliverySiteRepository;
import com.fpt.cmls.modules.customer.repository.CustomerRepository;
import com.fpt.cmls.modules.customer.service.CustomerService;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.repository.AuditLogRepository;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.security.CurrentUserProvider;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CustomerServiceImpl implements CustomerService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "customerCode",
            "name",
            "tier",
            "creditLimit",
            "currentDebt",
            "paymentTermDays",
            "status",
            "createdAt",
            "updatedAt");

    private final CustomerRepository customerRepository;
    private final CustomerDeliverySiteRepository customerDeliverySiteRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Transactional
    public CustomerListItemResponse createCustomer(CreateCustomerRequest request) {
        String normalizedCode = request.getCustomerCode().trim().toUpperCase(Locale.ROOT);
        if (customerRepository.existsByCustomerCodeIgnoreCase(normalizedCode)) {
            throw new BusinessException(
                    ErrorCode.DUPLICATE_RESOURCE,
                    String.format("Mã khách hàng '%s' đã tồn tại trong hệ thống", normalizedCode));
        }

        User actor = resolveCurrentActor();

        BigDecimal creditLimit = request.getCreditLimit() != null
                ? request.getCreditLimit()
                : BigDecimal.ZERO;
        Integer paymentTermDays = request.getPaymentTermDays() != null
                ? request.getPaymentTermDays()
                : (request.getTier() == CustomerTier.RETAIL ? 0 : 30);

        Customer customer = Customer.builder()
                .customerCode(normalizedCode)
                .name(request.getName().trim())
                .companyName(trimToNull(request.getCompanyName()))
                .taxCode(trimToNull(request.getTaxCode()))
                .tier(request.getTier())
                .phone(request.getPhone().trim())
                .email(trimToNull(request.getEmail()))
                .contactPerson(trimToNull(request.getContactPerson()))
                .billingAddress(trimToNull(request.getBillingAddress()))
                .creditLimit(creditLimit)
                .paymentTermDays(paymentTermDays)
                .status(CustomerStatus.ACTIVE)
                .notes(trimToNull(request.getNotes()))
                .createdBy(actor)
                .updatedBy(actor)
                .build();

        Customer saved = customerRepository.save(customer);
        return CustomerListItemResponse.from(saved);
    }

    @Override
    @Transactional
    public CustomerListItemResponse updateCustomerStatus(Long customerId, UpdateCustomerStatusRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        String.format("Không tìm thấy khách hàng với ID %d", customerId)));

        CustomerStatus oldStatus = customer.getStatus();
        CustomerStatus newStatus = request.getStatus();
        if (oldStatus == newStatus) {
            String statusLabel = newStatus == CustomerStatus.ACTIVE ? "Đang hoạt động" : "Ngừng giao dịch";
            throw new BusinessException(
                    ErrorCode.INVALID_STATE_TRANSITION,
                    String.format("Khách hàng hiện đã ở trạng thái '%s'", statusLabel));
        }

        User actor = resolveCurrentActor();

        customer.setStatus(newStatus);
        if (actor != null) {
            customer.setUpdatedBy(actor);
        }

        Customer saved = customerRepository.save(customer);

        String action = newStatus == CustomerStatus.INACTIVE ? "DEACTIVATE_CUSTOMER" : "REACTIVATE_CUSTOMER";
        auditLogRepository.save(AuditLog.builder()
                .actorUser(actor)
                .module(AuditModule.CUSTOMER)
                .action(action)
                .entityType("Customer")
                .entityId(saved.getId())
                .oldValues(Map.of("status", oldStatus.name()))
                .newValues(Map.of("status", newStatus.name()))
                .reason(trimToNull(request.getReason()))
                .build());

        return CustomerListItemResponse.from(saved);
    }

    @Override
    @Transactional
    public CustomerListItemResponse updateCustomer(Long customerId, UpdateCustomerRequest request) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        String.format("Không tìm thấy khách hàng với ID %d", customerId)));

        User actor = resolveCurrentActor();

        customer.setName(request.getName().trim());
        customer.setCompanyName(trimToNull(request.getCompanyName()));
        customer.setTaxCode(trimToNull(request.getTaxCode()));
        customer.setTier(request.getTier());
        customer.setPhone(request.getPhone().trim());
        customer.setEmail(trimToNull(request.getEmail()));
        customer.setContactPerson(trimToNull(request.getContactPerson()));
        customer.setBillingAddress(trimToNull(request.getBillingAddress()));
        if (request.getPaymentTermDays() != null) {
            customer.setPaymentTermDays(request.getPaymentTermDays());
        }
        customer.setNotes(trimToNull(request.getNotes()));
        if (actor != null) {
            customer.setUpdatedBy(actor);
        }

        Customer saved = customerRepository.save(customer);
        return CustomerListItemResponse.from(saved);
    }

    // TODO: Khi hoàn thiện luồng login
    // đổi sang
    // userRepository.getReferenceById(currentUserProvider.getCurrentUserId()) để
    // bắt buộc xác thực (401 AUTH_401).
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

    @Override
    @Transactional(readOnly = true)
    public CustomerDetailResponse getCustomerDetail(Long customerId) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        String.format("Không tìm thấy khách hàng với ID %d", customerId)));

        List<CustomerDeliverySiteResponse> deliverySites = customerDeliverySiteRepository
                .findByCustomerIdOrderByIsDefaultDescIsActiveDescIdAsc(customerId)
                .stream()
                .map(CustomerDeliverySiteResponse::from)
                .toList();

        CustomerDebtSummaryResponse debtSummary = customerRepository
                .findDebtSummaryByCustomerId(customerId)
                .map(CustomerDebtSummaryResponse::from)
                .orElseGet(() -> CustomerDebtSummaryResponse.fallbackFromCustomer(customer));

        return CustomerDetailResponse.from(customer, deliverySites, debtSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerListItemResponse> getCustomers(
            String search,
            CustomerTier tier,
            CustomerStatus status,
            int page,
            int size,
            String sortBy,
            String sortDir) {
        String normalizedSortBy = (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy.trim();
        if (!ALLOWED_SORT_FIELDS.contains(normalizedSortBy)) {
            throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    String.format("Trường sắp xếp '%s' không được hỗ trợ", normalizedSortBy));
        }

        Sort.Direction direction = parseSortDirection(sortDir);
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, normalizedSortBy));

        Specification<Customer> specification = buildFilterSpecification(search, tier, status);
        Page<Customer> customerPage = customerRepository.findAll(specification, pageable);

        return PageResponse.from(customerPage, CustomerListItemResponse::from);
    }

    private Sort.Direction parseSortDirection(String sortDir) {
        if (sortDir == null || sortDir.isBlank()) {
            return Sort.Direction.DESC;
        }
        String normalized = sortDir.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "ASC" -> Sort.Direction.ASC;
            case "DESC" -> Sort.Direction.DESC;
            default -> throw new BusinessException(
                    ErrorCode.INVALID_REQUEST,
                    String.format("Chiều sắp xếp '%s' không hợp lệ (chỉ chấp nhận 'asc' hoặc 'desc')", sortDir));
        };
    }

    private Specification<Customer> buildFilterSpecification(
            String search,
            CustomerTier tier,
            CustomerStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (tier != null) {
                predicates.add(cb.equal(root.get("tier"), tier));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (search != null && !search.isBlank()) {
                String pattern = "%" + escapeLikePattern(search.trim().toLowerCase(Locale.ROOT)) + "%";
                Predicate matchCode = cb.like(cb.lower(root.get("customerCode")), pattern, '\\');
                Predicate matchName = cb.like(cb.lower(root.get("name")), pattern, '\\');
                Predicate matchCompany = cb.like(cb.lower(root.get("companyName")), pattern, '\\');
                Predicate matchPhone = cb.like(cb.lower(root.get("phone")), pattern, '\\');
                Predicate matchEmail = cb.like(cb.lower(root.get("email")), pattern, '\\');
                Predicate matchTaxCode = cb.like(cb.lower(root.get("taxCode")), pattern, '\\');

                predicates.add(cb.or(
                        matchCode,
                        matchName,
                        matchCompany,
                        matchPhone,
                        matchEmail,
                        matchTaxCode));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private String escapeLikePattern(String value) {
        return value
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
    }
}
