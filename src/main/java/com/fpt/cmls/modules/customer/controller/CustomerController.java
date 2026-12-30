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
@Tag(name = "Customers", description = "Quản lý danh sách khách hàng và hạn mức công nợ (FE-15..23)")
public class CustomerController {

        private final CustomerService customerService;

        @GetMapping
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'ACCOUNTANT')")
        @Operation(summary = "[FE-15] Lấy danh sách khách hàng (tìm kiếm & lọc theo phân hạng)", description = "Hỗ trợ tìm kiếm không phân biệt hoa/thường theo mã KH, tên, công ty, SĐT, email, mã số thuế và lọc theo phân hạng (RETAIL, CONTRACTOR, AGENT) hoặc trạng thái (ACTIVE, INACTIVE).")
        public ResponseEntity<ApiResponse<PageResponse<CustomerListItemResponse>>> getCustomers(
                        @Parameter(description = "Từ khóa tìm kiếm (mã KH, tên, tên công ty, SĐT, email, mã số thuế)") @RequestParam(required = false) String search,

                        @Parameter(description = "Phân hạng khách hàng: RETAIL | CONTRACTOR | AGENT") @RequestParam(required = false) CustomerTier tier,

                        @Parameter(description = "Trạng thái khách hàng: ACTIVE | INACTIVE") @RequestParam(required = false) CustomerStatus status,

                        @Parameter(description = "Số trang (bắt đầu từ 0)") @RequestParam(defaultValue = "0") @Min(value = 0, message = "Số trang phải lớn hơn hoặc bằng 0") int page,

                        @Parameter(description = "Số bản ghi mỗi trang (1..100)") @RequestParam(defaultValue = "20") @Min(value = 1, message = "Kích thước trang phải lớn hơn hoặc bằng 1") @Max(value = 100, message = "Kích thước trang tối đa là 100") int size,

                        @Parameter(description = "Trường sắp xếp: id, customerCode, name, tier, creditLimit, currentDebt, paymentTermDays, status, createdAt, updatedAt") @RequestParam(defaultValue = "createdAt") String sortBy,

                        @Parameter(description = "Chiều sắp xếp: asc | desc") @RequestParam(defaultValue = "desc") String sortDir) {
                PageResponse<CustomerListItemResponse> response = customerService.getCustomers(
                                search,
                                tier,
                                status,
                                page,
                                size,
                                sortBy,
                                sortDir);
                return ResponseEntity.ok(ApiResponse.ok(response, "Lấy danh sách khách hàng thành công"));
        }

        @GetMapping("/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES', 'ACCOUNTANT')")
        @Operation(summary = "[FE-16] Xem chi tiết hồ sơ khách hàng, địa điểm giao hàng và tổng hợp công nợ", description = "Trả về thông tin chi tiết khách hàng, danh sách địa điểm công trình (mặc định & đang hoạt động lên trước) và tổng hợp công nợ lũy kế từ view v_customer_debt_summary.")
        public ResponseEntity<ApiResponse<CustomerDetailResponse>> getCustomerDetail(
                        @Parameter(description = "ID khách hàng (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long id) {
                CustomerDetailResponse response = customerService.getCustomerDetail(id);
                return ResponseEntity.ok(ApiResponse.ok(response, "Lấy chi tiết khách hàng thành công"));
        }

        @PostMapping
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "[FE-17] Tạo mới hồ sơ khách hàng", description = "Tạo hồ sơ khách hàng mới với thông tin liên hệ, phân hạng (RETAIL, CONTRACTOR, AGENT) và hạn mức công nợ ban đầu (currentDebt luôn khởi tạo bằng 0 ở DB).")
        public ResponseEntity<ApiResponse<CustomerListItemResponse>> createCustomer(
                        @Valid @RequestBody CreateCustomerRequest request) {
                CustomerListItemResponse response = customerService.createCustomer(request);
                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(ApiResponse.ok(response, "Tạo khách hàng mới thành công"));
        }

        @PutMapping("/{id}")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "[FE-18] Cập nhật hồ sơ và thông tin liên hệ khách hàng", description = "Cập nhật thông tin hồ sơ, liên hệ và phân hạng khách hàng. Không thay đổi số dư công nợ hoặc hạn mức tín dụng.")
        public ResponseEntity<ApiResponse<CustomerListItemResponse>> updateCustomer(
                        @Parameter(description = "ID khách hàng (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long id,
                        @Valid @RequestBody UpdateCustomerRequest request) {
                CustomerListItemResponse response = customerService.updateCustomer(id, request);
                return ResponseEntity.ok(ApiResponse.ok(response, "Cập nhật thông tin khách hàng thành công"));
        }

        @PatchMapping("/{id}/status")
        @PreAuthorize("hasAnyRole('ADMIN', 'SALES')")
        @Operation(summary = "[FE-19] Ngừng hoạt động hoặc kích hoạt lại tài khoản khách hàng", description = "Chuyển trạng thái khách hàng giữa ACTIVE và INACTIVE kèm ghi nhận nhật ký kiểm toán (audit_logs).")
        public ResponseEntity<ApiResponse<CustomerListItemResponse>> updateCustomerStatus(
                        @Parameter(description = "ID khách hàng (> 0)") @PathVariable @Positive(message = "ID khách hàng phải lớn hơn 0") Long id,
                        @Valid @RequestBody UpdateCustomerStatusRequest request) {
                CustomerListItemResponse response = customerService.updateCustomerStatus(id, request);
                String message = response.getStatus() == CustomerStatus.INACTIVE
                                ? "Đã ngừng hoạt động tài khoản khách hàng"
                                : "Đã kích hoạt lại tài khoản khách hàng";
                return ResponseEntity.ok(ApiResponse.ok(response, message));
        }

}
