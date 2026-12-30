package com.fixflow.service;

import com.fixflow.dto.MenuDTO;

import java.util.List;
import java.util.Map;

public interface SysMenuService {
    List<Map<String, Object>> tree();

    Long create(MenuDTO dto);

    void update(Long id, MenuDTO dto);

    void delete(Long id);
}
