package com.fpt.cmls.modules.customer.controller;

import com.fpt.cmls.common.dto.ApiResponse;
import com.fpt.cmls.modules.customer.dto.request.CreateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteRequest;
import com.fpt.cmls.modules.customer.dto.request.UpdateCustomerDeliverySiteStatusRequest;
import com.fpt.cmls.modules.customer.dto.response.CustomerDeliverySiteResponse;
import com.fpt.cmls.modules.customer.service.CustomerDeliverySiteService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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

import java.util.List;

@RestController
@RequestMapping("/api/customers/{customerId}/delivery-sites")
@RequiredArgsConstructor
@Validated
@Tag(name = "Customer Delivery Sites", description = "Manage multiple delivery site addresses per customer with road-access tags")
public class CustomerDeliverySiteController {

        private final CustomerDeliverySiteService customerDeliverySiteService;

        @GetMapping
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'ACCOUNTANT', 'DISPATCHER')")
        @Operation(summary = "List delivery sites for a customer", description = "Returns all delivery sites belonging to the customer ordered by default first, active first, then ID ascending. Supports optional filtering by active status.")
        public ResponseEntity<ApiResponse<List<CustomerDeliverySiteResponse>>> getDeliverySites(
                        @Parameter(description = "Customer ID (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long customerId,
                        @Parameter(description = "Optional filter by active status (true | false)") @RequestParam(required = false) Boolean isActive) {
                List<CustomerDeliverySiteResponse> response = customerDeliverySiteService.getDeliverySites(
                                customerId,
                                isActive);
                return ResponseEntity.ok(ApiResponse.ok(response, "Customer delivery sites retrieved successfully"));
        }

        @GetMapping("/{siteId}")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'ACCOUNTANT', 'DISPATCHER')")
        @Operation(summary = "Get a customer delivery site by ID", description = "Returns detailed information for a specific delivery site belonging to the given customer.")
        public ResponseEntity<ApiResponse<CustomerDeliverySiteResponse>> getDeliverySite(
                        @Parameter(description = "Customer ID (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long customerId,
                        @Parameter(description = "Delivery site ID (> 0)") @PathVariable @Positive(message = "ID địa điểm giao hàng phải lớn hơn 0") Long siteId) {
                CustomerDeliverySiteResponse response = customerDeliverySiteService.getDeliverySite(customerId, siteId);
                return ResponseEntity.ok(ApiResponse.ok(response, "Customer delivery site retrieved successfully"));
        }

        @PostMapping
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "Add a delivery site for a customer", description = "Creates a new delivery site with road-access tag (LARGE_TRUCK or SMALL_TRUCK_ALLEY). Setting isDefault=true clears any previous default site for the customer.")
        public ResponseEntity<ApiResponse<CustomerDeliverySiteResponse>> createDeliverySite(
                        @Parameter(description = "Customer ID (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long customerId,
                        @Valid @RequestBody CreateCustomerDeliverySiteRequest request) {
                CustomerDeliverySiteResponse response = customerDeliverySiteService.createDeliverySite(customerId,
                                request);
                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(ApiResponse.ok(response, "Customer delivery site created successfully"));
        }

        @PutMapping("/{siteId}")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "Update a customer delivery site", description = "Updates address, contact details, road-access tag (LARGE_TRUCK or SMALL_TRUCK_ALLEY), notes, and optionally default status.")
        public ResponseEntity<ApiResponse<CustomerDeliverySiteResponse>> updateDeliverySite(
                        @Parameter(description = "Customer ID (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long customerId,
                        @Parameter(description = "Delivery site ID (> 0)") @PathVariable @Positive(message = "ID địa điểm giao hàng phải lớn hơn 0") Long siteId,
                        @Valid @RequestBody UpdateCustomerDeliverySiteRequest request) {
                CustomerDeliverySiteResponse response = customerDeliverySiteService.updateDeliverySite(
                                customerId,
                                siteId,
                                request);
                return ResponseEntity.ok(ApiResponse.ok(response, "Customer delivery site updated successfully"));
        }

        @PatchMapping("/{siteId}/default")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "Set a delivery site as default", description = "Marks an active delivery site as the customer's default site and unsets any previous default site.")
        public ResponseEntity<ApiResponse<CustomerDeliverySiteResponse>> setDefaultDeliverySite(
                        @Parameter(description = "Customer ID (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long customerId,
                        @Parameter(description = "Delivery site ID (> 0)") @PathVariable @Positive(message = "ID địa điểm giao hàng phải lớn hơn 0") Long siteId) {
                CustomerDeliverySiteResponse response = customerDeliverySiteService.setDefaultDeliverySite(customerId,
                                siteId);
                return ResponseEntity
                                .ok(ApiResponse.ok(response, "Default customer delivery site updated successfully"));
        }

        @PatchMapping("/{siteId}/status")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "Activate or deactivate a customer delivery site", description = "Updates isActive status of a delivery site and records an entry in audit_logs. Deactivating a default site automatically clears its default flag.")
        public ResponseEntity<ApiResponse<CustomerDeliverySiteResponse>> updateDeliverySiteStatus(
                        @Parameter(description = "Customer ID (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long customerId,
                        @Parameter(description = "Delivery site ID (> 0)") @PathVariable @Positive(message = "ID địa điểm giao hàng phải lớn hơn 0") Long siteId,
                        @Valid @RequestBody UpdateCustomerDeliverySiteStatusRequest request) {
                CustomerDeliverySiteResponse response = customerDeliverySiteService.updateDeliverySiteStatus(
                                customerId,
                                siteId,
                                request);
                String message = Boolean.TRUE.equals(response.getIsActive())
                                ? "Customer delivery site reactivated successfully"
                                : "Customer delivery site deactivated successfully";
                return ResponseEntity.ok(ApiResponse.ok(response, message));
        }
}
