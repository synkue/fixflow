package com.fixflow.service;

import com.fixflow.dto.RoleDTO;
import com.fixflow.entity.SysRole;

import java.util.List;
import java.util.Map;

public interface SysRoleService {
    List<Map<String, Object>> list(String keyword);

    Long create(RoleDTO dto);

    void update(Long id, RoleDTO dto);

    void delete(Long id);

    List<Map<String, Object>> menuTree();
}
