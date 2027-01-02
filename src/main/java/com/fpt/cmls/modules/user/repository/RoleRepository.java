package com.fpt.cmls.modules.user.repository;

import com.fpt.cmls.modules.user.model.entity.Role;
import com.fpt.cmls.modules.user.model.enums.UserRole;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByCode(UserRole code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Role> findForUpdateByCode(UserRole code);
}
