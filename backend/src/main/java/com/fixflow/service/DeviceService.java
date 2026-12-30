package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.DeviceCategoryDTO;
import com.fixflow.dto.DeviceDTO;
import com.fixflow.entity.AstDeviceCategory;

import java.util.List;
import java.util.Map;

public interface DeviceService {
    PageResult<Map<String, Object>> page(long current, long size, String keyword, Long customerId, Long categoryId, String status);

    Map<String, Object> detail(Long id);

    Long create(DeviceDTO dto);

    void update(Long id, DeviceDTO dto);

    void delete(Long id);

    List<AstDeviceCategory> categories();

    Long createCategory(DeviceCategoryDTO dto);

    void updateCategory(Long id, DeviceCategoryDTO dto);

    void deleteCategory(Long id);
}
