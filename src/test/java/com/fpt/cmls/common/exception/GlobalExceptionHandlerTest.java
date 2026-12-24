package com.fpt.cmls.common.exception;

import com.fpt.cmls.common.dto.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("POST", "/api/test");
    }

    @Test
    void handleBusinessException_returnsConfiguredStatusAndCode() {
        BusinessException ex = new BusinessException(ErrorCode.CREDIT_LIMIT_EXCEEDED, "Khách hàng vượt hạn mức 300 triệu");

        ResponseEntity<ApiResponse<Void>> response = handler.handleBusinessException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().isSuccess()).isFalse();
        assertThat(response.getBody().getCode()).isEqualTo("BIZ_409_CREDIT_LIMIT");
        assertThat(response.getBody().getMessage()).isEqualTo("Khách hàng vượt hạn mức 300 triệu");
        assertThat(response.getBody().getPath()).isEqualTo("/api/test");
    }

    @Test
    void handleGistVehicleOverlap_returnsScheduleOverlapConflict() {
        SQLException pgEx = new SQLException(
                "ERROR: conflicting key value violates exclusion constraint \"excl_delivery_trips_vehicle_overlap\"",
                "23P01"
        );
        DataIntegrityViolationException ex = new DataIntegrityViolationException("GiST overlap", pgEx);

        ResponseEntity<ApiResponse<Void>> response = handler.handleDatabaseException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ErrorCode.SCHEDULE_OVERLAP_CONFLICT.getCode());
        assertThat(response.getBody().getMessage()).contains("Xe đã được phân công");
    }

    @Test
    void handleGistPriceOverlap_returnsPriceOverlapConflict() {
        SQLException pgEx = new SQLException(
                "ERROR: conflicting key value violates exclusion constraint \"excl_material_prices_no_overlap\"",
                "23P01"
        );
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Price overlap", pgEx);

        ResponseEntity<ApiResponse<Void>> response = handler.handleDatabaseException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ErrorCode.PRICE_OVERLAP_CONFLICT.getCode());
    }

    @Test
    void handleUniqueViolation_mapsKnownConstraintToVietnameseMessage() {
        SQLException pgEx = new SQLException(
                "ERROR: duplicate key value violates unique constraint \"users_username_key\"",
                "23505"
        );
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Duplicate", pgEx);

        ResponseEntity<ApiResponse<Void>> response = handler.handleDatabaseException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ErrorCode.DUPLICATE_RESOURCE.getCode());
        assertThat(response.getBody().getMessage()).isEqualTo("Tên đăng nhập đã tồn tại");
    }

    @Test
    void handleCompositeFkViolation_mapsSiteCustomerMismatch() {
        SQLException pgEx = new SQLException(
                "ERROR: insert or update on table \"sales_orders\" violates foreign key constraint \"fk_orders_site_customer\"",
                "23503"
        );
        DataIntegrityViolationException ex = new DataIntegrityViolationException("FK error", pgEx);

        ResponseEntity<ApiResponse<Void>> response = handler.handleDatabaseException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ErrorCode.FOREIGN_KEY_VIOLATION.getCode());
        assertThat(response.getBody().getMessage()).contains("Địa điểm giao hàng không thuộc về khách hàng");
    }

    @Test
    void handleCheckViolation_mapsOrderItemQuantities() {
        SQLException pgEx = new SQLException(
                "ERROR: new row for relation \"sales_order_items\" violates check constraint \"chk_order_item_quantities\"",
                "23514"
        );
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Check error", pgEx);

        ResponseEntity<ApiResponse<Void>> response = handler.handleDatabaseException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ErrorCode.CHECK_CONSTRAINT_VIOLATION.getCode());
    }

    @Test
    void handleTriggerClosedPeriod_returnsPeriodClosedConflict() {
        SQLException pgEx = new SQLException(
                "ERROR: Posting debt ledger entry blocked: date 2026-11-28 belongs to CLOSED accounting period 2026-11",
                "P0001"
        );
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Closed period", pgEx);

        ResponseEntity<ApiResponse<Void>> response = handler.handleDatabaseException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ErrorCode.ACCOUNTING_PERIOD_CLOSED.getCode());
        assertThat(response.getBody().getMessage()).contains("2026-11");
    }

    @Test
    void handleTriggerImmutableDeliveredTrip_returnsImmutableRecord() {
        SQLException pgEx = new SQLException(
                "ERROR: DELIVERED trip CH-202612-0001 core/financial fields are immutable",
                "P0001"
        );
        DataIntegrityViolationException ex = new DataIntegrityViolationException("Immutable trip", pgEx);

        ResponseEntity<ApiResponse<Void>> response = handler.handleDatabaseException(ex, request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(ErrorCode.IMMUTABLE_RECORD.getCode());
    }
}
