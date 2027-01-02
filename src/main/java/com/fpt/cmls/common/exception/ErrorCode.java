package com.fpt.cmls.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;

@Getter
@RequiredArgsConstructor
public enum ErrorCode {

        // --- Common / Validation ---
        INTERNAL_SERVER_ERROR("COMMON_500", HttpStatus.INTERNAL_SERVER_ERROR,
                        "Lỗi hệ thống nội bộ, vui lòng thử lại sau"),
        VALIDATION_ERROR("COMMON_400_VALIDATION", HttpStatus.BAD_REQUEST, "Dữ liệu đầu vào không hợp lệ"),
        INVALID_REQUEST("COMMON_400_REQUEST", HttpStatus.BAD_REQUEST, "Yêu cầu không đúng định dạng"),
        MISSING_PARAMETER("COMMON_400_PARAM", HttpStatus.BAD_REQUEST, "Thiếu tham số bắt buộc"),
        RESOURCE_NOT_FOUND("COMMON_404", HttpStatus.NOT_FOUND, "Không tìm thấy dữ liệu yêu cầu"),
        METHOD_NOT_ALLOWED("COMMON_405", HttpStatus.METHOD_NOT_ALLOWED, "Phương thức HTTP không được hỗ trợ"),
        CONFLICT("COMMON_409", HttpStatus.CONFLICT, "Xung đột dữ liệu"),

        // --- Authentication & Authorization ---
        UNAUTHORIZED("AUTH_401", HttpStatus.UNAUTHORIZED, "Bạn cần đăng nhập để thực hiện thao tác này"),
        INVALID_TOKEN("AUTH_401_INVALID_TOKEN", HttpStatus.UNAUTHORIZED, "Phiên đăng nhập không hợp lệ"),
        TOKEN_EXPIRED("AUTH_401_TOKEN_EXPIRED", HttpStatus.UNAUTHORIZED,
                        "Phiên đăng nhập đã hết hạn, vui lòng đăng nhập lại"),
        INVALID_CREDENTIALS("AUTH_401_CREDENTIALS", HttpStatus.UNAUTHORIZED,
                        "Tên đăng nhập hoặc mật khẩu không chính xác"),
        ACCOUNT_LOCKED("AUTH_403_LOCKED", HttpStatus.FORBIDDEN, "Tài khoản của bạn đang bị khóa"),
        ACCOUNT_INACTIVE("AUTH_403_INACTIVE", HttpStatus.FORBIDDEN, "Tài khoản của bạn đã ngừng hoạt động"),
        ACCESS_DENIED("AUTH_403_FORBIDDEN", HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này"),

        // --- PostgreSQL Constraints, GiST Exclusions & Triggers ---
        DUPLICATE_RESOURCE("DB_409_DUPLICATE", HttpStatus.CONFLICT, "Dữ liệu đã tồn tại trong hệ thống"),
        FOREIGN_KEY_VIOLATION("DB_409_REFERENCE", HttpStatus.CONFLICT,
                        "Dữ liệu tham chiếu không hợp lệ hoặc đang được sử dụng"),
        CHECK_CONSTRAINT_VIOLATION("DB_400_CHECK", HttpStatus.BAD_REQUEST,
                        "Dữ liệu vi phạm ràng buộc kiểm tra của hệ thống"),
        NOT_NULL_VIOLATION("DB_400_NOT_NULL", HttpStatus.BAD_REQUEST, "Thiếu trường dữ liệu bắt buộc"),
        SCHEDULE_OVERLAP_CONFLICT("DB_409_SCHEDULE_OVERLAP", HttpStatus.CONFLICT,
                        "Lịch điều phối bị trùng khung giờ cho xe hoặc tài xế"),
        PRICE_OVERLAP_CONFLICT("DB_409_PRICE_OVERLAP", HttpStatus.CONFLICT,
                        "Khoảng thời gian hiệu lực giá bị chồng lấn với mức giá khác"),
        ACCOUNTING_PERIOD_OVERLAP("DB_409_PERIOD_OVERLAP", HttpStatus.CONFLICT,
                        "Khoảng thời gian của kỳ kế toán bị chồng lấn với kỳ đã tồn tại"),
        ACCOUNTING_PERIOD_CLOSED("DB_409_PERIOD_CLOSED", HttpStatus.CONFLICT,
                        "Kỳ kế toán đã chốt sổ, không thể phát sinh hoặc sửa đổi chứng từ tài chính"),
        IMMUTABLE_RECORD("DB_409_IMMUTABLE", HttpStatus.CONFLICT,
                        "Bản ghi lịch sử hoặc đã chốt không được phép chỉnh sửa hoặc xóa"),
        LEDGER_INTEGRITY_ERROR("DB_409_LEDGER_INTEGRITY", HttpStatus.CONFLICT,
                        "Dữ liệu ghi sổ công nợ không hợp lệ hoặc số dư đã thay đổi đồng thời"),
        CONCURRENT_MODIFICATION("DB_409_CONCURRENT", HttpStatus.CONFLICT,
                        "Dữ liệu vừa được cập nhật bởi thao tác khác, vui lòng tải lại và thử lại"),

        // --- Reusable Business Domain Errors ---
        INSUFFICIENT_STOCK("BIZ_409_STOCK", HttpStatus.CONFLICT, "Tồn kho khả dụng không đủ cho số lượng yêu cầu"),
        CREDIT_LIMIT_EXCEEDED("BIZ_409_CREDIT_LIMIT", HttpStatus.CONFLICT,
                        "Đơn hàng vượt hạn mức tín dụng cho phép của khách hàng"),
        INVALID_STATE_TRANSITION("BIZ_409_STATE", HttpStatus.CONFLICT,
                        "Không thể chuyển trạng thái theo quy trình hiện tại"),
        BUSINESS_RULE_VIOLATION("BIZ_400_RULE", HttpStatus.BAD_REQUEST, "Thao tác vi phạm quy tắc nghiệp vụ"),

        // --- Customer ---
        CUSTOMER_NOT_FOUND("CUSTOMER_404", HttpStatus.NOT_FOUND, "Customer not found"),
        CUSTOMER_CODE_DUPLICATE("CUSTOMER_409_CODE_DUPLICATE", HttpStatus.CONFLICT, "Customer code already exists"),
        CUSTOMER_STATUS_UNCHANGED("CUSTOMER_409_STATUS_UNCHANGED", HttpStatus.CONFLICT,
                        "Customer is already in the target status"),
        CUSTOMER_INVALID_SORT_FIELD("CUSTOMER_400_INVALID_SORT_FIELD", HttpStatus.BAD_REQUEST,
                        "Unsupported customer sort field"),
        CUSTOMER_INVALID_SORT_DIRECTION("CUSTOMER_400_INVALID_SORT_DIRECTION", HttpStatus.BAD_REQUEST,
                        "Invalid customer sort direction"),

        // --- Customer & Delivery Sites ---
        DELIVERY_SITE_NOT_FOUND("CUSTOMER_SITE_404", HttpStatus.NOT_FOUND, "Customer delivery site not found"),
        DELIVERY_SITE_INACTIVE_DEFAULT("CUSTOMER_SITE_409_INACTIVE_DEFAULT", HttpStatus.CONFLICT,
                        "Cannot set an inactive delivery site as default"),
        DELIVERY_SITE_STATUS_UNCHANGED("CUSTOMER_SITE_409_STATUS_UNCHANGED", HttpStatus.CONFLICT,
                        "Customer delivery site is already in the target status");

        private final String code;
        private final HttpStatus httpStatus;
        private final String defaultMessage;
}
