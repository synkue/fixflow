package com.fixflow.service;

import com.fixflow.dto.DeptDTO;

import java.util.List;
import java.util.Map;

public interface SysDeptService {
    List<Map<String, Object>> tree();

    Long create(DeptDTO dto);

    void update(Long id, DeptDTO dto);

    void delete(Long id);
}
