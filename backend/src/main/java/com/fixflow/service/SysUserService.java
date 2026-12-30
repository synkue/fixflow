package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.UserDTO;

import java.util.Map;

public interface SysUserService {
    PageResult<Map<String, Object>> page(long current, long size, String keyword, Integer status, Long deptId);

    Map<String, Object> detail(Long id);

    Long create(UserDTO dto);

    void update(Long id, UserDTO dto);

    void delete(Long id);

    void resetPassword(Long id, String newPassword);
}
