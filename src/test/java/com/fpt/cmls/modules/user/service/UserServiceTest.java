package com.fpt.cmls.modules.user.service;

import com.fpt.cmls.common.dto.PageResponse;
import com.fpt.cmls.common.exception.BusinessException;
import com.fpt.cmls.common.exception.ErrorCode;
import com.fpt.cmls.modules.auth.repository.RefreshTokenRepository;
import com.fpt.cmls.modules.fleet.model.entity.Driver;
import com.fpt.cmls.modules.fleet.model.enums.DriverAvailabilityStatus;
import com.fpt.cmls.modules.fleet.model.enums.DriverLicenseClass;
import com.fpt.cmls.modules.fleet.repository.DriverRepository;
import com.fpt.cmls.modules.user.constant.PermissionCodes;
import com.fpt.cmls.modules.user.dto.CreateUserRequest;
import com.fpt.cmls.modules.user.dto.DriverProfileRequest;
import com.fpt.cmls.modules.user.dto.UpdateUserRequest;
import com.fpt.cmls.modules.user.dto.UserAccess;
import com.fpt.cmls.modules.user.dto.UserDetailResponse;
import com.fpt.cmls.modules.user.dto.UserFilterRequest;
import com.fpt.cmls.modules.user.dto.UserSummaryResponse;
import com.fpt.cmls.modules.user.model.entity.Role;
import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.AuditModule;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import com.fpt.cmls.modules.user.repository.RoleRepository;
import com.fpt.cmls.modules.user.repository.UserRepository;
import com.fpt.cmls.modules.user.service.impl.UserServiceImpl;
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
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private DriverRepository driverRepository;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CurrentUserProvider currentUserProvider;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private UserServiceImpl userService;

    private static AuthenticatedUser mockAdmin() {
        return AuthenticatedUser.fromUserAccess(new UserAccess(1L, "admin", "Nguyễn Văn Dũng",
                UserRole.ADMIN, UserStatus.ACTIVE, Set.of(PermissionCodes.USER_ROLE_ASSIGN)));
    }

    private static User buildUser(Long id, String username, UserRole role, UserStatus status) {
        return User.builder()
                .id(id)
                .username(username)
                .email(username + "@dunghien-vlxd.vn")
                .passwordHash("$2a$12$hashed")
                .fullName("User " + username)
                .phone("090510000" + id)
                .role(Role.builder().code(role).name(role.name()).build())
                .status(status)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }

    @Test
    @SuppressWarnings("unchecked")
    void getUsers_returnsPagedUserSummaries() {
        User sales = buildUser(2L, "sales01", UserRole.SALES, UserStatus.ACTIVE);
        when(userRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(sales), PageRequest.of(0, 20), 1));

        PageResponse<UserSummaryResponse> result = userService.getUsers(
                new UserFilterRequest("sales", UserRole.SALES, UserStatus.ACTIVE),
                0,
                20,
                "createdAt",
                "desc"
        );

        assertThat(result.getItems()).hasSize(1);
        assertThat(result.getItems().get(0).username()).isEqualTo("sales01");
        assertThat(result.getTotalElements()).isEqualTo(1);
    }

    @Test
    void getUserById_staffUser_returnsDetailWithoutDriverProfile() {
        User sales = buildUser(2L, "sales01", UserRole.SALES, UserStatus.ACTIVE);
        when(userRepository.findById(2L)).thenReturn(Optional.of(sales));

        UserDetailResponse detail = userService.getUserById(2L);

        assertThat(detail.id()).isEqualTo(2L);
        assertThat(detail.role()).isEqualTo(UserRole.SALES);
        assertThat(detail.driverProfile()).isNull();
        verify(driverRepository, never()).findByUserId(any());
    }

    @Test
    void getUserById_driverUser_returnsDetailWithDriverProfile() {
        User driverUser = buildUser(5L, "driver01", UserRole.DRIVER, UserStatus.ACTIVE);
        Driver driver = Driver.builder()
                .id(10L)
                .user(driverUser)
                .driverCode("TX-001")
                .licenseNumber("790123456789")
                .licenseClass(DriverLicenseClass.C)
                .licenseExpiryDate(LocalDate.of(2028, 12, 31))
                .availabilityStatus(DriverAvailabilityStatus.AVAILABLE)
                .build();

        when(userRepository.findById(5L)).thenReturn(Optional.of(driverUser));
        when(driverRepository.findByUserId(5L)).thenReturn(Optional.of(driver));

        UserDetailResponse detail = userService.getUserById(5L);

        assertThat(detail.driverProfile()).isNotNull();
        assertThat(detail.driverProfile().driverCode()).isEqualTo("TX-001");
        assertThat(detail.driverProfile().licenseClass()).isEqualTo(DriverLicenseClass.C);
    }

    @Test
    void getUserById_notFound_throwsResourceNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(99L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.RESOURCE_NOT_FOUND);
    }

    @Test
    void createUser_internalStaff_hashesPasswordSavesAndAudits() {
        User adminRef = buildUser(1L, "admin", UserRole.ADMIN, UserStatus.ACTIVE);
        when(roleRepository.findByCode(UserRole.SALES))
                .thenReturn(Optional.of(Role.builder().code(UserRole.SALES).name("Sales").build()));
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(mockAdmin()));
        when(userRepository.getReferenceById(1L)).thenReturn(adminRef);
        when(userRepository.existsByUsernameIgnoreCase("sales02")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("sales02@dunghien-vlxd.vn")).thenReturn(false);
        when(passwordEncoder.encode("Secret@123")).thenReturn("$2a$12$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(20L);
            return u;
        });

        CreateUserRequest req = new CreateUserRequest(
                "sales02",
                "Sales02@dunghien-vlxd.vn",
                "Secret@123",
                "Nguyễn Minh Khôi",
                "0905123456",
                UserRole.SALES,
                null
        );

        UserDetailResponse response = userService.createUser(req);

        assertThat(response.id()).isEqualTo(20L);
        assertThat(response.email()).isEqualTo("sales02@dunghien-vlxd.vn");
        assertThat(response.status()).isEqualTo(UserStatus.ACTIVE);
        assertThat(response.driverProfile()).isNull();

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertThat(userCaptor.getValue().getPasswordHash()).isEqualTo("$2a$12$encoded");
        verify(auditLogService).record(
                eq(AuditModule.USER),
                eq("CREATE_USER"),
                eq("USER"),
                eq(20L),
                isNull(),
                any(),
                isNull()
        );
    }

    @Test
    void createUser_driverWithProfile_savesUserDriverAndAudits() {
        User adminRef = buildUser(1L, "admin", UserRole.ADMIN, UserStatus.ACTIVE);
        when(roleRepository.findByCode(UserRole.DRIVER))
                .thenReturn(Optional.of(Role.builder().code(UserRole.DRIVER).name("Driver").build()));
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(mockAdmin()));
        when(userRepository.getReferenceById(1L)).thenReturn(adminRef);
        when(userRepository.existsByUsernameIgnoreCase("driver03")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("driver03@dunghien-vlxd.vn")).thenReturn(false);
        when(driverRepository.existsByDriverCodeIgnoreCase("TX-003")).thenReturn(false);
        when(driverRepository.existsByLicenseNumberIgnoreCase("430999888777")).thenReturn(false);
        when(passwordEncoder.encode("Secret@123")).thenReturn("$2a$12$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(21L);
            return u;
        });
        when(driverRepository.save(any(Driver.class))).thenAnswer(inv -> {
            Driver d = inv.getArgument(0);
            d.setId(31L);
            return d;
        });

        CreateUserRequest req = new CreateUserRequest(
                "driver03",
                "driver03@dunghien-vlxd.vn",
                "Secret@123",
                "Trần Văn Hải",
                "0905666777",
                UserRole.DRIVER,
                new DriverProfileRequest("TX-003", "430999888777", DriverLicenseClass.C, LocalDate.of(2029, 6, 30), "Xe ben 10T")
        );

        UserDetailResponse response = userService.createUser(req);

        assertThat(response.driverProfile()).isNotNull();
        assertThat(response.driverProfile().id()).isEqualTo(31L);
        assertThat(response.driverProfile().driverCode()).isEqualTo("TX-003");
        verify(driverRepository).save(any(Driver.class));
    }

    @Test
    void createUser_duplicateUsername_throwsConflict() {
        when(userRepository.existsByUsernameIgnoreCase("sales01")).thenReturn(true);

        CreateUserRequest req = new CreateUserRequest(
                "sales01", "new@dunghien-vlxd.vn", "Secret@123", "Test User", null, UserRole.SALES, null
        );

        assertThatThrownBy(() -> userService.createUser(req))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DUPLICATE_RESOURCE);
    }

    @Test
    void createUser_driverProfileForNonDriverRole_throwsValidationError() {
        when(userRepository.existsByUsernameIgnoreCase("acc02")).thenReturn(false);
        when(userRepository.existsByEmailIgnoreCase("acc02@dunghien-vlxd.vn")).thenReturn(false);

        CreateUserRequest req = new CreateUserRequest(
                "acc02",
                "acc02@dunghien-vlxd.vn",
                "Secret@123",
                "Kế toán 2",
                null,
                UserRole.ACCOUNTANT,
                new DriverProfileRequest("TX-999", "430000111222", DriverLicenseClass.B2, null, null)
        );

        assertThatThrownBy(() -> userService.createUser(req))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    void updateUser_reassignRole_updatesFieldsAndAuditsReassignRole() {
        User target = buildUser(2L, "sales01", UserRole.SALES, UserStatus.ACTIVE);
        User adminRef = buildUser(1L, "admin", UserRole.ADMIN, UserStatus.ACTIVE);

        when(userRepository.findForUpdateById(2L)).thenReturn(Optional.of(target));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("sales01@dunghien-vlxd.vn", 2L)).thenReturn(false);
        when(currentUserProvider.getCurrentUser()).thenReturn(mockAdmin());
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(mockAdmin()));
        when(roleRepository.findByCode(UserRole.DISPATCHER))
                .thenReturn(Optional.of(Role.builder().code(UserRole.DISPATCHER).name("Dispatcher").build()));
        when(userRepository.getReferenceById(1L)).thenReturn(adminRef);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateUserRequest req = new UpdateUserRequest(
                "Lê Thị Minh Anh (Điều phối)",
                "sales01@dunghien-vlxd.vn",
                "0905222333",
                null,
                UserRole.DISPATCHER,
                "Điều chuyển sang bộ phận điều phối"
        );

        UserDetailResponse updated = userService.updateUser(2L, req);

        assertThat(updated.role()).isEqualTo(UserRole.DISPATCHER);
        assertThat(updated.fullName()).isEqualTo("Lê Thị Minh Anh (Điều phối)");
        verify(auditLogService).record(
                eq(AuditModule.USER),
                eq("REASSIGN_ROLE"),
                eq("USER"),
                eq(2L),
                any(),
                any(),
                eq("Điều chuyển sang bộ phận điều phối")
        );
    }

    @Test
    void updateUser_whenRoleChangesWithoutPermission_rejectsTheUpdate() {
        // Arrange
        User target = buildUser(2L, "sales01", UserRole.SALES, UserStatus.ACTIVE);
        when(userRepository.findForUpdateById(2L)).thenReturn(Optional.of(target));
        when(currentUserProvider.getCurrentUser()).thenReturn(
                AuthenticatedUser.fromJwtClaims(1L, "admin", "Admin", UserRole.ADMIN));
        UpdateUserRequest request = new UpdateUserRequest(
                "Sales", target.getEmail(), null, null, UserRole.DISPATCHER, null);

        // Act
        Runnable update = () -> userService.updateUser(2L, request);

        // Assert
        assertThatThrownBy(update::run).isInstanceOfSatisfying(BusinessException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.ACCESS_DENIED));
        assertThat(target.getRole().getCode()).isEqualTo(UserRole.SALES);
        verify(userRepository, never()).save(any());
    }

    @Test
    void assignRole_whenDemotingLastActiveAdmin_preservesTheRole() {
        // Arrange
        User target = buildUser(9L, "admin2", UserRole.ADMIN, UserStatus.ACTIVE);
        when(userRepository.findForUpdateById(9L)).thenReturn(Optional.of(target));
        when(currentUserProvider.getCurrentUserId()).thenReturn(1L);
        when(roleRepository.findForUpdateByCode(UserRole.ADMIN)).thenReturn(Optional.of(target.getRole()));
        when(userRepository.countByRoleCodeAndStatus(UserRole.ADMIN, UserStatus.ACTIVE)).thenReturn(1L);

        // Act
        Runnable assign = () -> userService.assignRole(9L, UserRole.ACCOUNTANT);

        // Assert
        assertThatThrownBy(assign::run).isInstanceOfSatisfying(BusinessException.class,
                exception -> assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION));
        assertThat(target.getRole().getCode()).isEqualTo(UserRole.ADMIN);
    }

    @Test
    void updateUser_selfDemoteAdmin_throwsBusinessRuleViolation() {
        User admin = buildUser(1L, "admin", UserRole.ADMIN, UserStatus.ACTIVE);
        when(userRepository.findForUpdateById(1L)).thenReturn(Optional.of(admin));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("admin@dunghien-vlxd.vn", 1L)).thenReturn(false);
        when(currentUserProvider.getCurrentUser()).thenReturn(mockAdmin());

        UpdateUserRequest req = new UpdateUserRequest(
                "Admin", "admin@dunghien-vlxd.vn", null, null, UserRole.SALES, null
        );

        assertThatThrownBy(() -> userService.updateUser(1L, req))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION);
    }

    @Test
    void updateUser_demoteLastActiveAdmin_throwsBusinessRuleViolation() {
        User otherAdmin = buildUser(9L, "admin2", UserRole.ADMIN, UserStatus.ACTIVE);
        when(userRepository.findForUpdateById(9L)).thenReturn(Optional.of(otherAdmin));
        when(userRepository.existsByEmailIgnoreCaseAndIdNot("admin2@dunghien-vlxd.vn", 9L)).thenReturn(false);
        when(currentUserProvider.getCurrentUser()).thenReturn(mockAdmin());
        when(roleRepository.findForUpdateByCode(UserRole.ADMIN)).thenReturn(Optional.of(otherAdmin.getRole()));
        when(userRepository.countByRoleCodeAndStatus(UserRole.ADMIN, UserStatus.ACTIVE)).thenReturn(1L);

        UpdateUserRequest req = new UpdateUserRequest(
                "Admin 2", "admin2@dunghien-vlxd.vn", null, null, UserRole.ACCOUNTANT, null
        );

        assertThatThrownBy(() -> userService.updateUser(9L, req))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION);
    }

    @Test
    void lockUser_activeUser_locksRevokesRefreshTokensAndAudits() {
        User sales = buildUser(2L, "sales01", UserRole.SALES, UserStatus.ACTIVE);
        User adminRef = buildUser(1L, "admin", UserRole.ADMIN, UserStatus.ACTIVE);

        when(userRepository.findForUpdateById(2L)).thenReturn(Optional.of(sales));
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(mockAdmin()));
        when(userRepository.getReferenceById(1L)).thenReturn(adminRef);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(refreshTokenRepository.revokeAllActiveByUserId(eq(2L), any(Instant.class))).thenReturn(2);

        UserDetailResponse locked = userService.lockUser(2L, "Nhân viên nghỉ việc");

        assertThat(locked.status()).isEqualTo(UserStatus.LOCKED);
        verify(refreshTokenRepository).revokeAllActiveByUserId(eq(2L), any(Instant.class));
        verify(auditLogService).record(
                eq(AuditModule.USER),
                eq("LOCK_USER"),
                eq("USER"),
                eq(2L),
                any(),
                any(),
                eq("Nhân viên nghỉ việc")
        );
    }

    @Test
    void lockUser_missingReason_throwsValidationError() {
        assertThatThrownBy(() -> userService.lockUser(2L, "   "))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.VALIDATION_ERROR);
    }

    @Test
    void lockUser_selfLock_throwsBusinessRuleViolation() {
        User admin = buildUser(1L, "admin", UserRole.ADMIN, UserStatus.ACTIVE);
        when(userRepository.findForUpdateById(1L)).thenReturn(Optional.of(admin));
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(mockAdmin()));

        assertThatThrownBy(() -> userService.lockUser(1L, "Test tự khóa"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.BUSINESS_RULE_VIOLATION);
    }

    @Test
    void unlockUser_lockedUser_restoresActiveAndAudits() {
        User sales = buildUser(2L, "sales01", UserRole.SALES, UserStatus.LOCKED);
        User adminRef = buildUser(1L, "admin", UserRole.ADMIN, UserStatus.ACTIVE);

        when(userRepository.findForUpdateById(2L)).thenReturn(Optional.of(sales));
        when(currentUserProvider.getCurrentUserOptional()).thenReturn(Optional.of(mockAdmin()));
        when(userRepository.getReferenceById(1L)).thenReturn(adminRef);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserDetailResponse unlocked = userService.unlockUser(2L, "Khôi phục quyền làm việc");

        assertThat(unlocked.status()).isEqualTo(UserStatus.ACTIVE);
        verify(auditLogService).record(
                eq(AuditModule.USER),
                eq("UNLOCK_USER"),
                eq("USER"),
                eq(2L),
                any(),
                any(),
                eq("Khôi phục quyền làm việc")
        );
    }

    @Test
    void unlockUser_alreadyActive_throwsInvalidStateTransition() {
        User sales = buildUser(2L, "sales01", UserRole.SALES, UserStatus.ACTIVE);
        when(userRepository.findForUpdateById(2L)).thenReturn(Optional.of(sales));

        assertThatThrownBy(() -> userService.unlockUser(2L, "Mở khóa"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_STATE_TRANSITION);
    }
}
