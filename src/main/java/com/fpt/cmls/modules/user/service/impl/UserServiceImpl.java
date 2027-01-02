package com.fpt.cmls.modules.user.service.impl;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.auth.repository.RefreshTokenRepository;
import com.fpt.cmls.modules.fleet.model.entity.Driver;
import com.fpt.cmls.modules.fleet.model.enums.DriverAvailabilityStatus;
import com.fpt.cmls.modules.fleet.repository.DriverRepository;
import com.fpt.cmls.modules.user.constant.PermissionCodes;
import com.fpt.cmls.modules.user.dto.CreateUserRequest;
import com.fpt.cmls.modules.user.dto.DriverProfileRequest;
import com.fpt.cmls.modules.user.dto.UpdateUserRequest;
import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.dto.UserDetailResponse;
import com.fpt.cmls.modules.user.dto.UserFilterRequest;
import com.fpt.cmls.modules.user.dto.UserSummaryResponse;
import com.fpt.cmls.modules.user.mapper.RbacMapper;
import com.fpt.cmls.modules.user.model.entity.Role;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import com.fpt.cmls.modules.user.repository.RoleRepository;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.modules.user.repository.projection.UserAccessRow;
import com.fpt.cmls.modules.user.service.AuditLogService;
import com.fpt.cmls.modules.user.service.UserService;
import com.fpt.cmls.modules.user.service.UserSpecification;
import com.fpt.cmls.security.AuthenticatedUser;
import com.fpt.cmls.security.CurrentUserProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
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
    private final RoleRepository roleRepository;
    private final DriverRepository driverRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserProvider currentUserProvider;
    private final AuditLogService auditLogService;

    @Override
    @Transactional(readOnly = true)
    public Optional<UserAccess> findUserAccess(Long userId) {
        List<UserAccessRow> rows = userRepository.findAccessByUserId(userId);
        return rows.isEmpty() ? Optional.empty() : Optional.of(RbacMapper.toUserAccess(rows));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public User recordSuccessfulLogin(Long userId, String username, String authenticatedPasswordHash) {
        User user = userRepository.findForUpdateById(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_CREDENTIALS));

        if (user.getStatus() != UserStatus.ACTIVE
                || !user.getUsername().equalsIgnoreCase(username)
                || !user.getPasswordHash().equals(authenticatedPasswordHash)) {
            throw new BusinessException(ErrorCode.INVALID_CREDENTIALS);
        }

        user.recordSuccessfulLogin(Instant.now());
        return user;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public User lockActiveUserForRefresh(Long userId) {
        return userRepository.findForUpdateById(userId)
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_TOKEN));
    }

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
        String sortProperty = "role".equals(safeSortBy) ? "role.code" : safeSortBy;
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), Sort.by(direction, sortProperty));

        Specification<User> spec = UserSpecification.matchesFilters(filter);
        Page<User> resultPage = userRepository.findAll(spec, pageable);
        return PageResponse.from(resultPage, UserSummaryResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetailResponse getUserById(Long id) {
        User user = findUserOrThrow(id);
        Driver driver = user.getRole().getCode() == UserRole.DRIVER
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
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Email is already in use by another account");
        }

        DriverProfileRequest driverReq = request.driverProfile();
        if (driverReq != null && request.role() != UserRole.DRIVER) {
            throw new BusinessException(
                    ErrorCode.VALIDATION_ERROR,
                    "Driver profile can only be provided when role is DRIVER"
            );
        }
        if (driverReq != null) {
            if (driverRepository.existsByDriverCodeIgnoreCase(driverReq.driverCode().trim())) {
                throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Driver code already exists");
            }
            if (driverRepository.existsByLicenseNumberIgnoreCase(driverReq.licenseNumber().trim())) {
                throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Driver license number already exists");
            }
        }

        User actorRef = resolveActorReference();
        User newUser = User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(fullName)
                .phone(phone)
                .role(findRoleOrThrow(request.role()))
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
                savedUser.getRole().getCode(),
                savedDriver != null
        );

        return UserDetailResponse.from(savedUser, savedDriver);
    }

    @Override
    @Transactional
    public UserDetailResponse updateUser(Long id, UpdateUserRequest request) {
        User user = lockUserOrThrow(id);
        String email = request.email().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new BusinessException(ErrorCode.DUPLICATE_RESOURCE, "Email is already in use by another account");
        }

        Map<String, Object> oldValues = buildUserSnapshot(user);
        boolean roleChanged = user.getRole().getCode() != request.role();
        if (roleChanged) {
            AuthenticatedUser actor = currentUserProvider.getCurrentUser();
            if (actor.getAuthorities().stream()
                    .noneMatch(authority -> PermissionCodes.USER_ROLE_ASSIGN.equals(authority.getAuthority()))) {
                throw new BusinessException(ErrorCode.ACCESS_DENIED);
            }
            changeRole(user, request.role(), actor.getUserId());
        }

        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPhone(normalizeNullable(request.phone()));
        user.setAvatarUrl(normalizeNullable(request.avatarUrl()));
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
                savedUser.getRole().getCode(),
                roleChanged
        );

        Driver driver = savedUser.getRole().getCode() == UserRole.DRIVER
                ? driverRepository.findByUserId(savedUser.getId()).orElse(null)
                : null;
        return UserDetailResponse.from(savedUser, driver);
    }

    @Override
    @PreAuthorize("hasAuthority('" + PermissionCodes.USER_ROLE_ASSIGN + "')")
    @Transactional
    public void assignRole(Long userId, UserRole roleCode) {
        if (userId == null || userId <= 0 || roleCode == null) {
            throw new BusinessException(ErrorCode.INVALID_REQUEST);
        }

        User user = lockUserOrThrow(userId);
        UserRole previousRole = user.getRole().getCode();
        if (previousRole == roleCode) {
            return;
        }

        Long actorId = currentUserProvider.getCurrentUserId();
        changeRole(user, roleCode, actorId);
        user.setUpdatedBy(userRepository.getReferenceById(actorId));
        auditLogService.record(AuditModule.USER, "USER_ROLE_ASSIGNED", "USER", userId,
                Map.of("role", previousRole.name()), Map.of("role", roleCode.name()), null);
    }

    @Override
    @Transactional
    public UserDetailResponse lockUser(Long id, String reason) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Lock reason is required");
        }

        User user = lockUserOrThrow(id);
        if (user.getStatus() == UserStatus.LOCKED) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "User account is already locked");
        }

        Long actorId = currentUserProvider.getCurrentUserOptional()
                .map(AuthenticatedUser::getUserId)
                .orElse(null);

        if (actorId != null && actorId.equals(id)) {
            throw new BusinessException(
                    ErrorCode.BUSINESS_RULE_VIOLATION,
                    "You cannot lock your own account"
            );
        }

        protectLastActiveAdmin(user, "Cannot lock the last active administrator in the system");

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

        Driver driver = savedUser.getRole().getCode() == UserRole.DRIVER
                ? driverRepository.findByUserId(savedUser.getId()).orElse(null)
                : null;
        return UserDetailResponse.from(savedUser, driver);
    }

    @Override
    @Transactional
    public UserDetailResponse unlockUser(Long id, String reason) {
        User user = lockUserOrThrow(id);
        if (user.getStatus() == UserStatus.ACTIVE) {
            throw new BusinessException(ErrorCode.INVALID_STATE_TRANSITION, "User account is already active");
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

        Driver driver = savedUser.getRole().getCode() == UserRole.DRIVER
                ? driverRepository.findByUserId(savedUser.getId()).orElse(null)
                : null;
        return UserDetailResponse.from(savedUser, driver);
    }

    private User findUserOrThrow(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "User not found with ID: " + id
                ));
    }

    private User lockUserOrThrow(Long id) {
        return userRepository.findForUpdateById(id)
                .orElseThrow(() -> new BusinessException(
                        ErrorCode.RESOURCE_NOT_FOUND,
                        "User not found with ID: " + id
                ));
    }

    private Role findRoleOrThrow(UserRole roleCode) {
        return roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
    }

    private void changeRole(User user, UserRole roleCode, Long actorId) {
        if (user.getRole().getCode() == UserRole.ADMIN && roleCode != UserRole.ADMIN) {
            if (user.getId().equals(actorId)) {
                throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION,
                        "You cannot demote your own administrator role");
            }
            protectLastActiveAdmin(user, "Cannot demote the last active administrator in the system");
        }
        user.assignRole(findRoleOrThrow(roleCode));
    }

    private void protectLastActiveAdmin(User user, String message) {
        if (user.getRole().getCode() != UserRole.ADMIN || user.getStatus() != UserStatus.ACTIVE) {
            return;
        }
        // Lock the shared role row so changes to different admin accounts serialize.
        roleRepository.findForUpdateByCode(UserRole.ADMIN)
                .orElseThrow(() -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND));
        if (userRepository.countByRoleCodeAndStatus(UserRole.ADMIN, UserStatus.ACTIVE) <= 1) {
            throw new BusinessException(ErrorCode.BUSINESS_RULE_VIOLATION, message);
        }
    }

    private User resolveActorReference() {
        return currentUserProvider.getCurrentUserOptional()
                .map(AuthenticatedUser::getUserId)
                .map(userRepository::getReferenceById)
                .orElse(null);
    }

    private Map<String, Object> buildUserSnapshot(User user) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("username", user.getUsername());
        snapshot.put("email", user.getEmail());
        snapshot.put("fullName", user.getFullName());
        snapshot.put("phone", user.getPhone());
        snapshot.put("role", user.getRole().getCode().name());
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
