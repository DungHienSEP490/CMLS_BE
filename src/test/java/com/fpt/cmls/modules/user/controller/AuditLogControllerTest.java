package com.fpt.cmls.modules.user.controller;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.common.exception.GlobalExceptionHandler;
import com.fpt.cmls.modules.user.dto.AuditLogFilterRequest;
import com.fpt.cmls.modules.user.dto.AuditLogResponse;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.service.AuditLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableHandlerMethodArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuditLogControllerTest {

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuditLogController auditLogController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(auditLogController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .setCustomArgumentResolvers(new PageableHandlerMethodArgumentResolver())
                .build();
    }

    @Test
    void getAuditLogs_withFilters_returns200() throws Exception {
        AuditLogResponse log = new AuditLogResponse(
                1L, 1L, "admin", "Nguyễn Văn Dũng", UserRole.ADMIN,
                AuditModule.USER, "LOCK_USER", "USER", 2L,
                Map.of("status", "ACTIVE"), Map.of("status", "LOCKED"),
                "Tạm khóa", "127.0.0.1", Instant.parse("2026-12-24T08:00:00Z")
        );
        PageResponse<AuditLogResponse> page = PageResponse.<AuditLogResponse>builder()
                .items(List.of(log))
                .page(0)
                .size(20)
                .totalElements(1)
                .totalPages(1)
                .first(true)
                .last(true)
                .build();

        when(auditLogService.getAuditLogs(any(AuditLogFilterRequest.class), any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/api/audit-logs")
                        .param("actorUserId", "1")
                        .param("module", "USER")
                        .param("action", "LOCK_USER")
                        .param("fromDate", "2026-12-01T00:00:00Z")
                        .param("toDate", "2026-12-31T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.items[0].action").value("LOCK_USER"))
                .andExpect(jsonPath("$.data.items[0].module").value("USER"));
    }

    @Test
    void getAuditLogById_notFound_returns404() throws Exception {
        when(auditLogService.getAuditLogById(999L))
                .thenThrow(new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "Không tìm thấy nhật ký"));

        mockMvc.perform(get("/api/audit-logs/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_404"));
    }
}
