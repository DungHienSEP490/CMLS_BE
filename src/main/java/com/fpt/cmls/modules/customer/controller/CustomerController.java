package com.fpt.cmls.modules.customer.controller;

import com.fpt.cmls.common.dto.ApiResponse;
import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.modules.customer.dto.request.CreateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerStatusRequest;
import com.fpt.cmls.modules.customer.dto.response.CustomerDetailResponse;
import com.fpt.cmls.modules.customer.dto.response.CustomerListItemResponse;
import com.fpt.cmls.modules.customer.model.enums.CustomerStatus;
import com.fpt.cmls.modules.customer.model.enums.CustomerTier;
import com.fpt.cmls.modules.customer.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/customers")
@RequiredArgsConstructor
@Validated
@Tag(name = "Customers", description = "Manage customer profiles and credit limits")
public class CustomerController {

        private final CustomerService customerService;

        @GetMapping
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'ACCOUNTANT')")
        @Operation(summary = "List customers (search & filter by tier)", description = "Supports case-insensitive search by customer code, name, company name, phone, email, or tax code, and filtering by customer tier (RETAIL, CONTRACTOR, AGENT) or status (ACTIVE, INACTIVE).")
        public ResponseEntity<ApiResponse<PageResponse<CustomerListItemResponse>>> getCustomers(
                        @Parameter(description = "Search keyword (customer code, name, company name, phone, email, or tax code)") @RequestParam(required = false) String search,
                        @Parameter(description = "Customer tier: RETAIL | CONTRACTOR | AGENT") @RequestParam(required = false) CustomerTier tier,
                        @Parameter(description = "Customer status: ACTIVE | INACTIVE") @RequestParam(required = false) CustomerStatus status,
                        @Parameter(description = "Page index (0-based)") @RequestParam(defaultValue = "0") @Min(value = 0, message = "Số trang phải lớn hơn hoặc bằng 0") int page,
                        @Parameter(description = "Page size (1..100)") @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang phải lớn hơn hoặc bằng 1") @Max(value = 100, message = "Kích thước trang tối đa là 100") int size,
                        @Parameter(description = "Sort field: id, customerCode, name, tier, creditLimit, currentDebt, paymentTermDays, status, createdAt, updatedAt") @RequestParam(defaultValue = "createdAt") String sortBy,
                        @Parameter(description = "Sort direction: asc | desc") @RequestParam(defaultValue = "desc") String sortDir) {
                PageResponse<CustomerListItemResponse> response = customerService.getCustomers(
                                search,
                                tier,
                                status,
                                page,
                                size,
                                sortBy,
                                sortDir);
                return ResponseEntity.ok(ApiResponse.ok(response, "Customer list retrieved successfully"));
        }

        @GetMapping("/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'ACCOUNTANT')")
        @Operation(summary = "Get customer profile detail, delivery sites, and debt summary", description = "Returns detailed customer profile, delivery sites (default and active sites first), and cumulative debt summary from view v_customer_debt_summary.")
        public ResponseEntity<ApiResponse<CustomerDetailResponse>> getCustomerDetail(
                        @Parameter(description = "Customer ID (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long id) {
                CustomerDetailResponse response = customerService.getCustomerDetail(id);
                return ResponseEntity.ok(ApiResponse.ok(response, "Customer details retrieved successfully"));
        }

        @PostMapping
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "Create a new customer profile", description = "Creates a new customer profile with contact details, tier (RETAIL, CONTRACTOR, AGENT), and initial credit limit (currentDebt is always initialized to 0 in DB).")
        public ResponseEntity<ApiResponse<CustomerListItemResponse>> createCustomer(
                        @Valid @RequestBody CreateCustomerRequest request) {
                CustomerListItemResponse response = customerService.createCustomer(request);
                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(ApiResponse.ok(response, "Customer created successfully"));
        }

        @PutMapping("/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "Update customer profile and contact information", description = "Updates customer profile, contact information, and tier. Does not modify current debt balance or credit limit.")
        public ResponseEntity<ApiResponse<CustomerListItemResponse>> updateCustomer(
                        @Parameter(description = "Customer ID (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long id,
                        @Valid @RequestBody UpdateCustomerRequest request) {
                CustomerListItemResponse response = customerService.updateCustomer(id, request);
                return ResponseEntity.ok(ApiResponse.ok(response, "Customer updated successfully"));
        }

        @PatchMapping("/{id}/status")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "Deactivate or reactivate a customer account", description = "Transitions customer status between ACTIVE and INACTIVE and records an entry in audit_logs.")
        public ResponseEntity<ApiResponse<CustomerListItemResponse>> updateCustomerStatus(
                        @Parameter(description = "Customer ID (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long id,
                        @Valid @RequestBody UpdateCustomerStatusRequest request) {
                CustomerListItemResponse response = customerService.updateCustomerStatus(id, request);
                String message = response.getStatus() == CustomerStatus.INACTIVE
                                ? "Customer account deactivated successfully"
                                : "Customer account reactivated successfully";
                return ResponseEntity.ok(ApiResponse.ok(response, message));
        }

}
