package com.fpt.cmls.modules.user.service.impl;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.auth.repository.RefreshTokenRepository;
import com.fpt.cmls.modules.fleet.model.entity.Driver;
import com.fpt.cmls.modules.fleet.model.enums.DriverAvailabilityStatus;
import com.fpt.cmls.modules.fleet.repository.DriverRepository;
import com.fpt.cmls.modules.user.dto.CreateUserRequest;
import com.fpt.cmls.modules.user.dto.DriverProfileRequest;
import com.fpt.cmls.modules.user.dto.UpdateUserRequest;
import com.fpt.cmls.modules.user.dto.UserDetailResponse;
import com.fpt.cmls.modules.user.dto.UserFilterRequest;
import com.fpt.cmls.modules.user.dto.UserSummaryResponse;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.modules.user.service.AuditLogService;
import com.fpt.cmls.modules.user.service.UserService;
import com.fpt.cmls.security.AuthenticatedUser;
import com.fpt.cmls.security.CurrentUserProvider;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id",
            "username",
            "email",
            "fullName",
            "role",
            "status",
            "lastLoginAt",
            "createdAt",
            "updatedAt"
    );

    private final UserRepository userRepository;
    private final DriverRepository driverRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<UserSummaryResponse> getUsers(
            UserFilterRequest filter,
            int page,
            int size,
            String sortBy,
            String sortDir
    ) {
        String safeSortBy = (sortBy != null && ALLOWED_SORT_FIELDS.contains(sortBy)) ? sortBy : "createdAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(direction, safeSortBy));

        Specification<User> spec = buildSpecification(filter);
        Page<User> resultPage = userRepository.findAll(spec, pageable);
        return PageResponse.from(resultPage, UserSummaryResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetailResponse getUserById(Long id) {
        User user = findUserOrThrow(id);
        Driver driver = user.getRole() == UserRole.DRIVER
                ? driverRepository.findByUserId(user.getId()).orElse(null)
                : null;
        return UserDetailResponse.from(user, driver);
    }

    @Override
    @Transactional
    public UserDetailResponse createUser(CreateUserRequest request) {
        String username = request.username().trim();
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String fullName = request.fullName().trim();
        String phone = normalizeNullable(request.phone());

        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Tên đăng nhập đã tồn tại");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Email đã được sử dụng cho tài khoản khác");
        }

        DriverProfileRequest driverReq = request.driverProfile();
        if (driverReq != null && request.role() != UserRole.DRIVER) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Chỉ được khai báo hồ sơ tài xế khi vai trò là DRIVER"
            );
        }
        if (driverReq != null) {
            if (driverRepository.existsByDriverCodeIgnoreCase(driverReq.driverCode().trim())) {
                throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Mã tài xế đã tồn tại");
            }
            if (driverRepository.existsByLicenseNumberIgnoreCase(driverReq.licenseNumber().trim())) {
                throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Số giấy phép lái xe đã tồn tại");
            }
        }

        User actorRef = resolveActorReference();
        User newUser = User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(fullName)
                .phone(phone)
                .role(request.role())
                .status(UserStatus.ACTIVE)
                .createdBy(actorRef)
                .updatedBy(actorRef)
                .build();

        User savedUser = userRepository.save(newUser);

        Driver savedDriver = null;
        if (request.role() == UserRole.DRIVER && driverReq != null) {
            Driver driver = Driver.builder()
                    .user(savedUser)
                    .driverCode(driverReq.driverCode().trim())
                    .licenseNumber(driverReq.licenseNumber().trim())
                    .licenseClass(driverReq.licenseClass())
                    .licenseExpiryDate(driverReq.licenseExpiryDate())
                    .availabilityStatus(DriverAvailabilityStatus.AVAILABLE)
                    .notes(normalizeNullable(driverReq.notes()))
                    .build();
            savedDriver = driverRepository.save(driver);
        }

        Map<String, Object> newValues = buildUserSnapshot(savedUser);
        if (savedDriver != null) {
            newValues.put("driverCode", savedDriver.getDriverCode());
            newValues.put("licenseNumber", savedDriver.getLicenseNumber());
            newValues.put("licenseClass", savedDriver.getLicenseClass().name());
        }

        auditLogService.record(
                AuditModule.USER,
                "CREATE_USER",
                "USER",
                savedUser.getId(),
                null,
                newValues,
                null
        );

        log.info(
                "Created user id={} username={} role={} withDriverProfile={}",
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getRole(),
                savedDriver != null
        );

        return UserDetailResponse.from(savedUser, savedDriver);
    }

    @Override
    @Transactional
    public UserDetailResponse updateUser(Long id, UpdateUserRequest request) {
        User user = findUserOrThrow(id);
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Email đã được sử dụng cho tài khoản khác");
        }

        Long actorId = currentUserProvider.getCurrentUserOptional()
                .map(AuthenticatedUser::getUserId)
                .orElse(null);

        boolean roleChanged = user.getRole() != request.role();
        if (roleChanged) {
            if (actorId != null && actorId.equals(id) && request.role() != UserRole.ADMIN) {
                throw new BusinessException(
                        ErrorCode.BUSINESS_RULE_VIOLATION,
                        "Bạn không thể tự thay đổi vai trò quản trị viên của chính mình"
                );
            }
            if (user.getRole() == UserRole.ADMIN
                    && request.role() != UserRole.ADMIN
                    && user.getStatus() == UserStatus.ACTIVE
                    && userRepository.countByRoleAndStatus(UserRole.ADMIN, UserStatus.ACTIVE) <= 1) {
                throw new BusinessException(
                        ErrorCode.BUSINESS_RULE_VIOLATION,
                        "Không thể hạ quyền quản trị viên đang hoạt động cuối cùng của hệ thống"
                );
            }
        }

        Map<String, Object> oldValues = buildUserSnapshot(user);

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(normalizeNullable(request.phone()));
        user.setAvatarUrl(normalizeNullable(request.avatarUrl()));
        user.setRole(request.role());
        user.setUpdatedBy(resolveActorReference());

        User savedUser = userRepository.save(user);
        Map<String, Object> newValues = buildUserSnapshot(savedUser);

        auditLogService.record(
                AuditModule.USER,
                roleChanged ? "REASSIGN_ROLE" : "UPDATE_USER",
                "USER",
                savedUser.getId(),
                oldValues,
                newValues,
                request.reason()
        );

        log.info(
                "Updated user id={} username={} role={} roleChanged={}",
                savedUser.getId(),
                savedUser.getUsername(),
                savedUser.getRole(),
                roleChanged
        );

        Driver driver = savedUser.getRole() == UserRole.DRIVER
                ? driverRepository.findByUserId(savedUser.getId()).orElse(null)
                : null;
        return UserDetailResponse.from(savedUser, driver);
    }

    @Override
    @Transactional
    public UserDetailResponse lockUser(Long id, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Vui lòng nhập lý do khóa tài khoản");
        }

        User user = findUserOrThrow(id);
        if (user.getStatus() == UserStatus.LOCKED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Tài khoản này đã bị khóa trước đó");
        }

        Long actorId = currentUserProvider.getCurrentUserOptional()
                .map(AuthenticatedUser::getUserId)
                .orElse(null);

        if (actorId != null && actorId.equals(id)) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Bạn không thể tự khóa tài khoản của chính mình"
            );
        }

        if (user.getRole() == UserRole.ADMIN
                && user.getStatus() == UserStatus.ACTIVE
                && userRepository.countByRoleAndStatus(UserRole.ADMIN, UserStatus.ACTIVE) <= 1) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Không thể khóa quản trị viên đang hoạt động cuối cùng của hệ thống"
            );
        }

        Map<String, Object> oldValues = Map.of("status", user.getStatus().name());

        user.setStatus(UserStatus.LOCKED);
        user.setUpdatedBy(resolveActorReference());
        User savedUser = userRepository.save(user);

        int revokedTokens = refreshTokenRepository.revokeAllActiveByUserId(id, Instant.now());

        Map<String, Object> newValues = new LinkedHashMap<>();
        newValues.put("status", savedUser.getStatus().name());
        newValues.put("revokedRefreshTokens", revokedTokens);

        auditLogService.record(
                AuditModule.USER,
                "LOCK_USER",
                "USER",
                savedUser.getId(),
                oldValues,
                newValues,
                reason.trim()
        );

        log.info(
                "Locked user id={} username={} revokedRefreshTokens={}",
                savedUser.getId(),
                savedUser.getUsername(),
                revokedTokens
        );

        Driver driver = savedUser.getRole() == UserRole.DRIVER
                ? driverRepository.findByUserId(savedUser.getId()).orElse(null)
                : null;
        return UserDetailResponse.from(savedUser, driver);
    }

    @Override
    @Transactional
    public UserDetailResponse unlockUser(Long id, String reason) {
        User user = findUserOrThrow(id);
        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "Tài khoản này hiện đang hoạt động");
        }

        Map<String, Object> oldValues = Map.of("status", user.getStatus().name());

        user.setStatus(UserStatus.ACTIVE);
        user.setUpdatedBy(resolveActorReference());
        User savedUser = userRepository.save(user);

        Map<String, Object> newValues = Map.of("status", savedUser.getStatus().name());

        auditLogService.record(
                AuditModule.USER,
                "UNLOCK_USER",
                "USER",
                savedUser.getId(),
                oldValues,
                newValues,
                reason
        );

        log.info("Unlocked user id={} username={}", savedUser.getId(), savedUser.getUsername());

        Driver driver = savedUser.getRole() == UserRole.DRIVER
                ? driverRepository.findByUserId(savedUser.getId()).orElse(null)
                : null;
        return UserDetailResponse.from(savedUser, driver);
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "Không tìm thấy người dùng với ID: " + id
                ));
    }

    private User resolveActorReference() {
        return currentUserProvider.getCurrentUserOptional()
                .map(AuthenticatedUser::getUserId)
                .map(userRepository::getReferenceById)
                .orElse(null);
    }

    private Specification<User> buildSpecification(UserFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter == null) {
                return cb.conjunction();
            }

            if (filter.keyword() != null && !filter.keyword().isBlank()) {
                String pattern = "%" + filter.keyword().trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("username")), pattern),
                        cb.like(cb.lower(root.get("fullName")), pattern),
                        cb.like(cb.lower(root.get("email")), pattern),
                        cb.like(cb.lower(cb.coalesce(root.get("phone"), "")), pattern)
                ));
            }
            if (filter.role() != null) {
                predicates.add(cb.equal(root.get("role"), filter.role()));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Map<String, Object> buildUserSnapshot(User user) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("username", user.getUsername());
        snapshot.put("email", user.getEmail());
        snapshot.put("fullName", user.getFullName());
        snapshot.put("phone", user.getPhone());
        snapshot.put("role", user.getRole() != null ? user.getRole().name() : null);
        snapshot.put("status", user.getStatus() != null ? user.getStatus().name() : null);
        return snapshot;
    }

    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
