package com.fpt.cmls.modules.user.repository;

import com.fpt.cmls.modules.user.model.entity.RolePermission;
import com.fpt.cmls.modules.user.model.entity.RolePermissionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {
}
