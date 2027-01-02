package com.fpt.cmls.modules.user.repository.projection;

import com.fpt.cmls.modules.user.model.enums.UserRole;
import com.fpt.cmls.modules.user.model.enums.UserStatus;

public interface UserAccessRow {

    Long getUserId();

    String getUsername();

    String getFullName();

    UserRole getRole();

    UserStatus getStatus();

    String getPermissionCode();
}
