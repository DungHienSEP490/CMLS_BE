package com.fpt.cmls.modules.user.service.impl;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.user.dto.AuditLogFilterRequest;
import com.fpt.cmls.modules.user.dto.AuditLogResponse;
import com.fpt.cmls.modules.user.model.entity.AuditLog;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.repository.AuditLogRepository;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.modules.user.service.AuditLogService;
import com.fpt.cmls.security.AuthenticatedUser;
import com.fpt.cmls.security.CurrentUserProvider;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuditLogServiceImpl implements AuditLogService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "module",
            "action",
            "entityType",
            "entityId",
            "createdAt"
    );

    private final AuditLogRepository auditLogRepository;
    private final UserRepository userRepository;
    private final CurrentUserProvider currentUserProvider;

    @Override
    @Transactional
    public AuditLog record(
            AuditModule module,
            String action,
            String entityType,
            Long entityId,
            Map<String, Object> oldValues,
            Map<String, Object> newValues,
            String reason
    ) {
        User actorRef = currentUserProvider.getCurrentUserOptional()
                .map(AuthenticatedUser::getUserId)
                .map(userRepository::getReferenceById)
                .orElse(null);

        AuditLog entry = AuditLog.builder()
                .actorUser(actorRef)
                .module(module)
                .action(action)
                .entityType(entityType)
                .entityId(entityId)
                .oldValues(oldValues)
                .newValues(newValues)
                .reason(reason != null && !reason.isBlank() ? reason.trim() : null)
                .ipAddress(resolveClientIp())
                .build();

        AuditLog saved = auditLogRepository.save(entry);
        log.info(
                "Recorded audit log id={} module={} action={} entityType={} entityId={} actorUserId={}",
                saved.getId(),
                saved.getModule(),
                saved.getAction(),
                saved.getEntityType(),
                saved.getEntityId(),
                actorRef != null ? actorRef.getId() : null
        );
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> getAuditLogs(
            AuditLogFilterRequest filter,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        if (filter != null && filter.fromDate() != null && filter.toDate() != null
                && filter.fromDate().isAfter(filter.toDate())) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Thời gian bắt đầu không được lớn hơn thời gian kết thúc"
            );
        }

        String safeSortBy = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(direction, safeSortBy));

        Specification<AuditLog> spec = buildSpecification(filter);
        Page<AuditLog> resultPage = auditLogRepository.findAll(spec, pageable);
        return PageResponse.from(resultPage, AuditLogResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public AuditLogResponse getAuditLogById(Long id) {
        AuditLog log = auditLogRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy nhật ký hệ thống với ID: " + id
                ));
        return AuditLogResponse.from(log);
    }

    private Specification<AuditLog> buildSpecification(AuditLogFilterRequest filter) {
        return (root, query, cb) -> {
            if (query != null && Long.class != query.getResultType() && long.class != query.getResultType()) {
                root.fetch("actorUser", JoinType.LEFT);
            }

            List<Predicate> predicates = new ArrayList<>();
            if (filter == null) {
                return cb.conjunction();
            }

            if (filter.actorUserId() != null) {
                predicates.add(cb.equal(root.get("actorUser").get("id"), filter.actorUserId()));
            }
            if (filter.module() != null) {
                predicates.add(cb.equal(root.get("module"), filter.module()));
            }
            if (filter.action() != null && !filter.action().isBlank()) {
                String pattern = "%" + filter.action().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.like(cb.lower(root.get("action")), pattern));
            }
            if (filter.entityType() != null && !filter.entityType().isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("entityType")),
                        filter.entityType().trim().toLowerCase(Locale.ROOT)
                ));
            }
            if (filter.entityId() != null) {
                predicates.add(cb.equal(root.get("entityId"), filter.entityId()));
            }
            if (filter.fromDate() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.fromDate()));
            }
            if (filter.toDate() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.toDate()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private String resolveClientIp() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (!(attrs instanceof ServletRequestAttributes servletAttrs)) {
            return null;
        }
        HttpServletRequest request = servletAttrs.getRequest();
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
