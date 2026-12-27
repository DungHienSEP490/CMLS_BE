package com.fpt.cmls.modules.user.service;

import com.fpt.cmls.modules.user.dto.response.PermissionResponse;

import java.util.List;

public interface PermissionService {

    /**
     * Lists permissions in the catalog ordered by code.
     *
     * @return the permission catalog
     */
    List<PermissionResponse> listPermissions();
}
