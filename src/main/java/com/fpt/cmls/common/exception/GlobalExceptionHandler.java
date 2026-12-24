package com.fpt.cmls.common.exception;

import com.fpt.cmls.common.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.jpa.JpaSystemException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.lang.reflect.Method;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Pattern QUOTED_CONSTRAINT_PATTERN = Pattern.compile("constraint \"([^\"]+)\"", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLOSED_PERIOD_PATTERN = Pattern.compile("CLOSED accounting period\\s+([A-Za-z0-9_-]+)");

    // Map known PostgreSQL unique / composite-FK / check / GiST constraint names to Vietnamese messages
    private static final Map<String, String> UNIQUE_CONSTRAINT_MESSAGES = Map.ofEntries(
            Map.entry("users_username_key", "Tên đăng nhập đã tồn tại"),
            Map.entry("users_email_key", "Email đã được sử dụng cho tài khoản khác"),
            Map.entry("customers_customer_code_key", "Mã khách hàng đã tồn tại"),
            Map.entry("material_categories_code_key", "Mã danh mục vật liệu đã tồn tại"),
            Map.entry("materials_material_code_key", "Mã vật liệu đã tồn tại"),
            Map.entry("vehicles_plate_number_key", "Biển số xe đã tồn tại trong hệ thống"),
            Map.entry("drivers_user_id_key", "Tài khoản này đã được liên kết với một hồ sơ tài xế khác"),
            Map.entry("drivers_license_number_key", "Số giấy phép lái xe đã tồn tại"),
            Map.entry("quotations_quotation_code_key", "Mã báo giá đã tồn tại"),
            Map.entry("sales_orders_order_code_key", "Mã đơn hàng đã tồn tại"),
            Map.entry("delivery_trips_trip_code_key", "Mã chuyến giao hàng đã tồn tại"),
            Map.entry("payments_payment_code_key", "Mã phiếu thu đã tồn tại"),
            Map.entry("accounting_periods_period_code_key", "Mã kỳ kế toán đã tồn tại"),
            Map.entry("driver_cash_handovers_handover_code_key", "Mã biên bản bàn giao tiền mặt đã tồn tại"),
            Map.entry("debt_reconciliations_reconciliation_code_key", "Mã biên bản đối chiếu công nợ đã tồn tại"),
            Map.entry("uq_customer_default_site", "Khách hàng chỉ được phép có một địa điểm giao hàng mặc định"),
            Map.entry("uq_quotation_item_material", "Vật liệu này đã tồn tại trong báo giá"),
            Map.entry("uq_order_item_material", "Vật liệu này đã tồn tại trong đơn hàng"),
            Map.entry("uq_sales_orders_quotation", "Báo giá này đã được chuyển đổi thành đơn hàng trước đó"),
            Map.entry("uq_credit_approval_pending_order", "Đơn hàng này đang có một yêu cầu phê duyệt hạn mức chờ xử lý"),
            Map.entry("uq_debt_ledger_trip", "Chuyến giao hàng này đã được ghi nợ vào sổ cái công nợ"),
            Map.entry("uq_debt_ledger_payment_type", "Phiếu thu này đã được hạch toán loại bút toán tương ứng"),
            Map.entry("uq_debt_ledger_customer_seq", "Xung đột số thứ tự bút toán sổ cái công nợ, vui lòng thử lại")
    );

    private static final Map<String, String> FK_CONSTRAINT_MESSAGES = Map.ofEntries(
            Map.entry("fk_orders_site_customer", "Địa điểm giao hàng không thuộc về khách hàng đã chọn"),
            Map.entry("fk_quotations_site_customer", "Địa điểm giao hàng không thuộc về khách hàng đã chọn"),
            Map.entry("fk_order_item_price_material", "Bản ghi giá không khớp với vật liệu được đặt"),
            Map.entry("fk_quotation_item_price_material", "Bản ghi giá không khớp với vật liệu được báo giá"),
            Map.entry("fk_trips_order_item_composite", "Chuyến giao hàng không khớp với đơn hàng và vật liệu của dòng đơn")
    );

    private static final Map<String, String> CHECK_CONSTRAINT_MESSAGES = Map.ofEntries(
            Map.entry("chk_order_item_quantities", "Tổng khối lượng điều phối, đã giao và giải phóng vượt quá khối lượng đặt hàng"),
            Map.entry("chk_materials_stock_non_negative", "Tồn kho hoặc số lượng giữ chỗ không hợp lệ (không được âm hoặc giữ chỗ vượt tồn kho)"),
            Map.entry("chk_stock_after_non_negative", "Số dư tồn kho sau biến động không được âm"),
            Map.entry("chk_trips_schedule_window", "Thời gian kết thúc dự kiến của chuyến phải sau thời gian bắt đầu"),
            Map.entry("chk_price_effective_range", "Thời gian hết hiệu lực giá phải sau thời gian bắt đầu hiệu lực"),
            Map.entry("chk_period_dates", "Ngày kết thúc kỳ kế toán phải lớn hơn hoặc bằng ngày bắt đầu"),
            Map.entry("chk_ledger_ref_entry_matrix", "Loại bút toán sổ cái không khớp với loại chứng từ tham chiếu"),
            Map.entry("chk_ledger_adj_approval", "Bút toán điều chỉnh công nợ bắt buộc có mã lý do và người phê duyệt"),
            Map.entry("chk_orders_close_audit", "Đóng hoặc hủy đơn hàng bắt buộc phải nhập lý do"),
            Map.entry("chk_trips_failed_audit", "Chuyến giao thất bại bắt buộc có thời điểm và lý do thất bại"),
            Map.entry("chk_trips_cancelled_audit", "Hủy chuyến bắt buộc có thời điểm và lý do hủy"),
            Map.entry("chk_payments_void_audit", "Hủy phiếu thu bắt buộc có người duyệt, thời điểm và lý do hủy"),
            Map.entry("chk_cod_handover_links", "Khoản thu COD đã bàn giao bắt buộc liên kết với biên bản bàn giao và phiếu thu")
    );

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(
            BusinessException ex,
            HttpServletRequest request
    ) {
        ErrorCode errorCode = ex.getErrorCode();
        log.warn("Business exception [{}] at {}: {}", errorCode.getCode(), request.getRequestURI(), ex.getMessage());
        return buildResponse(errorCode, ex.getMessage(), ex.getFieldErrors(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
        }
        return buildResponse(
                ErrorCode.VALIDATION_ERROR,
                ErrorCode.VALIDATION_ERROR.getDefaultMessage(),
                fieldErrors,
                request
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> {
            String propertyPath = v.getPropertyPath() != null ? v.getPropertyPath().toString() : "param";
            fieldErrors.putIfAbsent(propertyPath, v.getMessage());
        });
        return buildResponse(
                ErrorCode.VALIDATION_ERROR,
                ErrorCode.VALIDATION_ERROR.getDefaultMessage(),
                fieldErrors,
                request
        );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiResponse<Void>> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        log.warn("Malformed JSON request at {}: {}", request.getRequestURI(), ex.getMessage());
        return buildResponse(
                ErrorCode.INVALID_REQUEST,
                "Nội dung JSON không hợp lệ hoặc sai kiểu dữ liệu",
                null,
                request
        );
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiResponse<Void>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request
    ) {
        String message = String.format("Tham số '%s' có giá trị không hợp lệ: '%s'", ex.getName(), ex.getValue());
        return buildResponse(ErrorCode.INVALID_REQUEST, message, null, request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiResponse<Void>> handleMissingParam(
            MissingServletRequestParameterException ex,
            HttpServletRequest request
    ) {
        String message = String.format("Thiếu tham số bắt buộc '%s'", ex.getParameterName());
        return buildResponse(ErrorCode.MISSING_PARAMETER, message, null, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiResponse<Void>> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request
    ) {
        String message = String.format("Phương thức '%s' không được hỗ trợ cho đường dẫn này", ex.getMethod());
        return buildResponse(ErrorCode.METHOD_NOT_ALLOWED, message, null, request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request
    ) {
        return buildResponse(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy tài nguyên yêu cầu", null, request);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentials(
            BadCredentialsException ex,
            HttpServletRequest request
    ) {
        return buildResponse(ErrorCode.INVALID_CREDENTIALS, ErrorCode.INVALID_CREDENTIALS.getDefaultMessage(), null, request);
    }

    @ExceptionHandler(LockedException.class)
    public ResponseEntity<ApiResponse<Void>> handleLocked(
            LockedException ex,
            HttpServletRequest request
    ) {
        return buildResponse(ErrorCode.ACCOUNT_LOCKED, ErrorCode.ACCOUNT_LOCKED.getDefaultMessage(), null, request);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleDisabled(
            DisabledException ex,
            HttpServletRequest request
    ) {
        return buildResponse(ErrorCode.ACCOUNT_INACTIVE, ErrorCode.ACCOUNT_INACTIVE.getDefaultMessage(), null, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthentication(
            AuthenticationException ex,
            HttpServletRequest request
    ) {
        return buildResponse(ErrorCode.UNAUTHORIZED, ErrorCode.UNAUTHORIZED.getDefaultMessage(), null, request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        return buildResponse(ErrorCode.ACCESS_DENIED, ErrorCode.ACCESS_DENIED.getDefaultMessage(), null, request);
    }

    @ExceptionHandler({
            OptimisticLockingFailureException.class,
            PessimisticLockingFailureException.class,
            CannotAcquireLockException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleLockingFailure(
            DataAccessException ex,
            HttpServletRequest request
    ) {
        log.warn("Concurrent locking failure at {}: {}", request.getRequestURI(), ex.getMessage());
        return buildResponse(ErrorCode.CONCURRENT_MODIFICATION, ErrorCode.CONCURRENT_MODIFICATION.getDefaultMessage(), null, request);
    }

    @ExceptionHandler({
            DataIntegrityViolationException.class,
            JpaSystemException.class,
            DataAccessException.class
    })
    public ResponseEntity<ApiResponse<Void>> handleDatabaseException(
            DataAccessException ex,
            HttpServletRequest request
    ) {
        SQLException sqlException = extractSqlException(ex);
        if (sqlException != null) {
            return translatePostgresException(sqlException, ex, request);
        }
        log.error("Unhandled data access exception at {}", request.getRequestURI(), ex);
        return buildResponse(ErrorCode.CONFLICT, ErrorCode.CONFLICT.getDefaultMessage(), null, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericException(
            Exception ex,
            HttpServletRequest request
    ) {
        log.error("Unexpected error at {}", request.getRequestURI(), ex);
        return buildResponse(
                ErrorCode.INTERNAL_SERVER_ERROR,
                ErrorCode.INTERNAL_SERVER_ERROR.getDefaultMessage(),
                null,
                request
        );
    }

    private ResponseEntity<ApiResponse<Void>> translatePostgresException(
            SQLException sqlEx,
            Throwable originalEx,
            HttpServletRequest request
    ) {
        String sqlState = sqlEx.getSQLState();
        String constraintName = extractConstraintName(sqlEx, originalEx);
        String rawMessage = sqlEx.getMessage() != null ? sqlEx.getMessage() : "";

        log.warn("PostgreSQL error [state={}, constraint={}] at {}: {}",
                sqlState, constraintName, request.getRequestURI(), rawMessage);

        if (sqlState == null) {
            return buildResponse(ErrorCode.CONFLICT, ErrorCode.CONFLICT.getDefaultMessage(), null, request);
        }

        return switch (sqlState) {
            case "23P01" -> handleExclusionViolation(constraintName, rawMessage, request);
            case "23505" -> handleUniqueViolation(constraintName, request);
            case "23503" -> handleForeignKeyViolation(constraintName, rawMessage, request);
            case "23514" -> handleCheckViolation(constraintName, request);
            case "23502" -> buildResponse(ErrorCode.NOT_NULL_VIOLATION, ErrorCode.NOT_NULL_VIOLATION.getDefaultMessage(), null, request);
            case "P0001" -> handleTriggerRaiseException(rawMessage, request);
            case "40001", "40P01" -> buildResponse(ErrorCode.CONCURRENT_MODIFICATION, ErrorCode.CONCURRENT_MODIFICATION.getDefaultMessage(), null, request);
            default -> buildResponse(ErrorCode.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_SERVER_ERROR.getDefaultMessage(), null, request);
        };
    }

    private ResponseEntity<ApiResponse<Void>> handleExclusionViolation(
            String constraintName,
            String rawMessage,
            HttpServletRequest request
    ) {
        String normalized = normalizeConstraint(constraintName);
        if ("excl_delivery_trips_vehicle_overlap".equals(normalized) || rawMessage.contains("excl_delivery_trips_vehicle_overlap")) {
            return buildResponse(
                    ErrorCode.SCHEDULE_OVERLAP_CONFLICT,
                    "Xe đã được phân công một chuyến giao hàng khác trùng khung giờ",
                    null,
                    request
            );
        }
        if ("excl_delivery_trips_driver_overlap".equals(normalized) || rawMessage.contains("excl_delivery_trips_driver_overlap")) {
            return buildResponse(
                    ErrorCode.SCHEDULE_OVERLAP_CONFLICT,
                    "Tài xế đã có chuyến giao hàng khác trùng khung giờ",
                    null,
                    request
            );
        }
        if ("excl_material_prices_no_overlap".equals(normalized) || rawMessage.contains("excl_material_prices_no_overlap")) {
            return buildResponse(
                    ErrorCode.PRICE_OVERLAP_CONFLICT,
                    "Khoảng thời gian hiệu lực giá bị chồng lấn với mức giá đã tồn tại cho cùng vật liệu và hạng khách",
                    null,
                    request
            );
        }
        if ("excl_accounting_periods_no_overlap".equals(normalized) || rawMessage.contains("excl_accounting_periods_no_overlap")) {
            return buildResponse(
                    ErrorCode.ACCOUNTING_PERIOD_OVERLAP,
                    "Khoảng thời gian của kỳ kế toán bị chồng lấn với một kỳ kế toán khác",
                    null,
                    request
            );
        }
        return buildResponse(ErrorCode.CONFLICT, "Dữ liệu bị trùng lặp khoảng thời gian với bản ghi đã tồn tại", null, request);
    }

    private ResponseEntity<ApiResponse<Void>> handleUniqueViolation(String constraintName, HttpServletRequest request) {
        String normalized = normalizeConstraint(constraintName);
        String message = UNIQUE_CONSTRAINT_MESSAGES.getOrDefault(
                normalized,
                ErrorCode.DUPLICATE_RESOURCE.getDefaultMessage()
        );
        return buildResponse(ErrorCode.DUPLICATE_RESOURCE, message, null, request);
    }

    private ResponseEntity<ApiResponse<Void>> handleForeignKeyViolation(
            String constraintName,
            String rawMessage,
            HttpServletRequest request
    ) {
        String normalized = normalizeConstraint(constraintName);
        String mapped = FK_CONSTRAINT_MESSAGES.get(normalized);
        if (mapped != null) {
            return buildResponse(ErrorCode.FOREIGN_KEY_VIOLATION, mapped, null, request);
        }
        if (rawMessage.toLowerCase(Locale.ROOT).contains("still referenced")) {
            return buildResponse(
                    ErrorCode.FOREIGN_KEY_VIOLATION,
                    "Không thể xóa dữ liệu vì đang được tham chiếu bởi chứng từ hoặc lịch sử khác",
                    null,
                    request
            );
        }
        return buildResponse(
                ErrorCode.FOREIGN_KEY_VIOLATION,
                "Dữ liệu liên kết không tồn tại hoặc không hợp lệ",
                null,
                request
        );
    }

    private ResponseEntity<ApiResponse<Void>> handleCheckViolation(String constraintName, HttpServletRequest request) {
        String normalized = normalizeConstraint(constraintName);
        String message = CHECK_CONSTRAINT_MESSAGES.getOrDefault(
                normalized,
                ErrorCode.CHECK_CONSTRAINT_VIOLATION.getDefaultMessage()
        );
        return buildResponse(ErrorCode.CHECK_CONSTRAINT_VIOLATION, message, null, request);
    }

    private ResponseEntity<ApiResponse<Void>> handleTriggerRaiseException(String rawMessage, HttpServletRequest request) {
        if (rawMessage.contains("CLOSED accounting period")) {
            Matcher m = CLOSED_PERIOD_PATTERN.matcher(rawMessage);
            String msg = m.find()
                    ? String.format("Kỳ kế toán %s đã chốt sổ, không thể phát sinh hoặc sửa đổi chứng từ tài chính", m.group(1))
                    : ErrorCode.ACCOUNTING_PERIOD_CLOSED.getDefaultMessage();
            return buildResponse(ErrorCode.ACCOUNTING_PERIOD_CLOSED, msg, null, request);
        }
        if (rawMessage.contains("strictly append-only")) {
            return buildResponse(
                    ErrorCode.IMMUTABLE_RECORD,
                    "Dữ liệu sổ cái hoặc lịch sử kiểm toán chỉ cho phép ghi thêm, không được sửa hoặc xóa",
                    null,
                    request
            );
        }
        if (rawMessage.contains("DELIVERED trip") || rawMessage.contains("Finalized trip") || rawMessage.contains("Terminal trip status")) {
            return buildResponse(
                    ErrorCode.IMMUTABLE_RECORD,
                    "Chuyến giao hàng đã hoàn tất hoặc kết thúc không thể sửa thông tin cốt lõi, đổi trạng thái hoặc xóa",
                    null,
                    request
            );
        }
        if (rawMessage.contains("Historical unit price") || rawMessage.contains("Activated or historical price") || rawMessage.contains("Expired price schedule")) {
            return buildResponse(
                    ErrorCode.IMMUTABLE_RECORD,
                    "Bảng giá lịch sử hoặc đang áp dụng không thể sửa đơn giá trực tiếp hoặc xóa; hãy tạo mức giá mới",
                    null,
                    request
            );
        }
        if (rawMessage.contains("Posted payment") || rawMessage.contains("Voided payment")) {
            return buildResponse(
                    ErrorCode.IMMUTABLE_RECORD,
                    "Phiếu thu đã ghi sổ không thể sửa thông tin cốt lõi hoặc khôi phục sau khi đã hủy",
                    null,
                    request
            );
        }
        if (rawMessage.contains("current_debt is derived")) {
            return buildResponse(
                    ErrorCode.IMMUTABLE_RECORD,
                    "Số dư công nợ khách hàng được đồng bộ tự động từ sổ cái, không thể chỉnh sửa trực tiếp",
                    null,
                    request
            );
        }
        if (rawMessage.contains("Stale balance_before")
                || rawMessage.contains("Invalid seq_no")
                || rawMessage.contains("Ledger DEBIT")
                || rawMessage.contains("Ledger CREDIT")
                || rawMessage.contains("Ledger payment")
                || rawMessage.contains("Ledger DELIVERY_TRIP")
                || rawMessage.contains("Ledger customer_id")) {
            return buildResponse(
                    ErrorCode.LEDGER_INTEGRITY_ERROR,
                    ErrorCode.LEDGER_INTEGRITY_ERROR.getDefaultMessage(),
                    null,
                    request
            );
        }
        return buildResponse(ErrorCode.CONFLICT, ErrorCode.CONFLICT.getDefaultMessage(), null, request);
    }

    private SQLException extractSqlException(Throwable ex) {
        Throwable current = ex;
        while (current != null) {
            if (current instanceof SQLException sqlEx) {
                return sqlEx;
            }
            current = current.getCause();
        }
        return null;
    }

    private String extractConstraintName(SQLException sqlEx, Throwable originalEx) {
        // 1. Check Hibernate ConstraintViolationException if present in cause chain
        Throwable current = originalEx;
        while (current != null) {
            if (current instanceof org.hibernate.exception.ConstraintViolationException hEx
                    && hEx.getConstraintName() != null
                    && !hEx.getConstraintName().isBlank()) {
                return hEx.getConstraintName();
            }
            current = current.getCause();
        }

        // 2. Check PostgreSQL PSQLException#getServerErrorMessage()#getConstraint() without compile-time driver coupling
        try {
            Method getServerErrorMessage = sqlEx.getClass().getMethod("getServerErrorMessage");
            Object serverErrorMessage = getServerErrorMessage.invoke(sqlEx);
            if (serverErrorMessage != null) {
                Method getConstraint = serverErrorMessage.getClass().getMethod("getConstraint");
                Object constraint = getConstraint.invoke(serverErrorMessage);
                if (constraint instanceof String name && !name.isBlank()) {
                    return name;
                }
            }
        } catch (ReflectiveOperationException ignored) {
            // Fall through to regex extraction on generic SQLException
        }

        // 3. Regex fallback from message: constraint "constraint_name"
        if (sqlEx.getMessage() != null) {
            Matcher matcher = QUOTED_CONSTRAINT_PATTERN.matcher(sqlEx.getMessage());
            if (matcher.find()) {
                return matcher.group(1);
            }
        }
        return null;
    }

    private String normalizeConstraint(String constraintName) {
        if (constraintName == null) {
            return "";
        }
        return constraintName.trim().toLowerCase(Locale.ROOT);
    }

    private ResponseEntity<ApiResponse<Void>> buildResponse(
            ErrorCode errorCode,
            String message,
            Map<String, String> fieldErrors,
            HttpServletRequest request
    ) {
        ApiResponse<Void> body = ApiResponse.error(errorCode, message, fieldErrors, request.getRequestURI());
        return ResponseEntity.status(errorCode.getHttpStatus()).body(body);
    }
}
