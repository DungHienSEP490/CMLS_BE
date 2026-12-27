package com.fpt.cmls.modules.user.repository;

import com.fpt.cmls.modules.user.model.entity.Permission;
import com.fpt.cmls.modules.user.model.entity.RolePermission;
import com.fpt.cmls.modules.user.model.entity.RolePermissionId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RolePermissionRepository extends JpaRepository<RolePermission, RolePermissionId> {

    @Query("""
            select permission
            from RolePermission rolePermission
            join rolePermission.permission permission
            where rolePermission.id.roleId = :roleId
            order by permission.code
            """)
    List<Permission> findPermissionsByRoleId(@Param("roleId") Long roleId);
}
