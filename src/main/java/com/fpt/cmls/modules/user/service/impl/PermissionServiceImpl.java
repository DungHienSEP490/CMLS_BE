package com.fpt.cmls.modules.user.service.impl;

import com.fpt.cmls.modules.user.dto.response.PermissionResponse;
import com.fpt.cmls.modules.user.mapper.RbacMapper;
import com.fpt.cmls.modules.user.repository.PermissionRepository;
import com.fpt.cmls.modules.user.service.PermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PermissionServiceImpl implements PermissionService {

    private final PermissionRepository permissionRepository;

    @Override
    @Transactional(readOnly = true)
    public List<PermissionResponse> listPermissions() {
        return permissionRepository.findAll(Sort.by("code")).stream()
                .map(RbacMapper::toPermissionResponse)
                .toList();
    }
}
