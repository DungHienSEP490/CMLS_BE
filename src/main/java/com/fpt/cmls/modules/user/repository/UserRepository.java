package com.fpt.cmls.modules.user.repository;

import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import com.fpt.cmls.modules.user.repository.projection.UserAccessRow;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @EntityGraph(attributePaths = "role")
    Optional<User> findByUsernameIgnoreCase(String username);

    long countByRoleCodeAndStatus(UserRole roleCode, UserStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findForUpdateById(Long id);

    @Query("""
            select account.id as userId, account.username as username, account.fullName as fullName,
                   role.code as role, account.status as status, permission.code as permissionCode
            from User account
            join account.role role
            left join RolePermission rolePermission on rolePermission.role = role
            left join rolePermission.permission permission
            where account.id = :userId
            """)
    List<UserAccessRow> findAccessByUserId(@Param("userId") Long userId);
}
