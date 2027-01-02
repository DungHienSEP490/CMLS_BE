package com.fpt.cmls.modules.user.repository;

import com.fpt.cmls.modules.user.model.entity.User;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long>, JpaSpecificationExecutor<User> {

    boolean existsByUsernameIgnoreCase(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    long countByRoleAndStatus(UserRole role, UserStatus status);
}
