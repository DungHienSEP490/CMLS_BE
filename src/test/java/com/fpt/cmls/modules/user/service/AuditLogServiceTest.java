package com.fpt.cmls.modules.user.service;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.user.dto.AuditLogFilterRequest;
import com.fpt.cmls.modules.user.dto.AuditLogResponse;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.entity.Role;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.repository.AuditLogRepository;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.modules.user.service.impl.AuditLogServiceImpl;
import com.fpt.cmls.security.AuthenticatedUser;
import com.fpt.cmls.security.CurrentUserProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @InjectMocks
    private AuditLogServiceImpl auditLogService;

    @Test
    void record_withAuthenticatedActor_savesAppendOnlyAuditLog() {
        AuthenticatedUser actor = AuthenticatedUser.fromJwtClaims(1L, "admin", "Nguyễn Văn Dũng", UserRole.ADMIN);
        Role admin = Role.builder().code(UserRole.ADMIN).name("Admin").build();
        User actorEntity = User.builder().id(1L).username("admin").fullName("Nguyễn Văn Dũng").role(admin).build();

        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(actor));
        when(userRepository.getReferenceById(1L)).thenReturn(actorEntity);
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(inv -> {
            AuditLog saved = inv.getArgument(0);
            saved.setId(100L);
            return saved;
        });

        AuditLog result = auditLogService.record(
                AuditModule.DEBT,
                "VOID_PAYMENT",
                "PAYMENT",
                55L,
                Map.of("status", "POSTED"),
                Map.of("status", "VOIDED"),
                "Nhập sai số tiền"
        );

        assertThat(result.getId()).isEqualTo(100L);
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());
        assertThat(captor.getValue().getActorUser().getId()).isEqualTo(1L);
        assertThat(captor.getValue().getModule()).isEqualTo(AuditModule.DEBT);
        assertThat(captor.getValue().getReason()).isEqualTo("Nhập sai số tiền");
    }

    @Test
    void record_withoutAuthenticatedActor_savesSystemAuditLog() {
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.empty());
        when(auditLogRepository.save(any(AuditLog.class))).thenAnswer(inv -> inv.getArgument(0));

        AuditLog result = auditLogService.record(
                AuditModule.ORDER,
                "AUTO_EXPIRE",
                "QUOTATION",
                12L,
                null,
                Map.of("status", "EXPIRED"),
                null
        );

        assertThat(result.getActorUser()).isNull();
        assertThat(result.getAction()).isEqualTo("AUTO_EXPIRE");
    }

    @Test
    @SuppressWarnings("unchecked")
    void getAuditLogs_withFilters_returnsPagedAuditLogs() {
        Role accountant = Role.builder().code(UserRole.ACCOUNTANT).name("Accountant").build();
        User actor = User.builder().id(4L).username("accountant01").fullName("Phạm Thị Thu Hiền").role(accountant).build();
        AuditLog log = AuditLog.builder()
                .id(1L)
                .actorUser(actor)
                .module(AuditModule.DEBT)
                .action("CREATE_PAYMENT")
                .entityType("PAYMENT")
                .entityId(10L)
                .newValues(Map.of("amount", 50000000))
                .createdAt(Instant.parse("2026-12-20T10:00:00Z"))
                .build();

        when(auditLogRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(log), PageRequest.of(0, 20), 1));

        AuditLogFilterRequest filter = new AuditLogFilterRequest(
                4L,
                AuditModule.DEBT,
                "CREATE_PAYMENT",
                null,
                null,
                Instant.parse("2026-12-01T00:00:00Z"),
                Instant.parse("2026-12-31T23:59:59Z")
        );

        PageResponse<AuditLogResponse> response = auditLogService.getAuditLogs(filter, 0, 20, "createdAt", "desc");

        assertThat(response.getItems()).hasSize(1);
        assertThat(response.getItems().get(0).actorUsername()).isEqualTo("accountant01");
        assertThat(response.getItems().get(0).module()).isEqualTo(AuditModule.DEBT);
    }

    @Test
    void getAuditLogs_fromDateAfterToDate_throwsValidationError() {
        AuditLogFilterRequest filter = new AuditLogFilterRequest(
                null,
                null,
                null,
                null,
                null,
                Instant.parse("2026-12-31T00:00:00Z"),
                Instant.parse("2026-12-01T00:00:00Z")
        );

        assertThatThrownBy(() -> auditLogService.getAuditLogs(filter, 0, 20, "createdAt", "desc"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    void getAuditLogById_notFound_throwsResourceNotFound() {
        when(auditLogRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> auditLogService.getAuditLogById(999L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
    }
}
