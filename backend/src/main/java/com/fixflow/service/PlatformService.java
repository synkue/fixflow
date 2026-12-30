package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.PlanDTO;
import com.fixflow.dto.RenewDTO;
import com.fixflow.dto.TenantCreateDTO;
import com.fixflow.entity.TntOrder;
import com.fixflow.entity.TntPlan;

import java.util.List;
import java.util.Map;

public interface PlatformService {
    PageResult<Map<String, Object>> tenants(long current, long size, String keyword, String status);

    Map<String, Object> tenantDetail(Long id);

    Long createTenant(TenantCreateDTO dto);

    Map<String, Object> registerTenant(TenantCreateDTO dto, String ip);

    void approveTenant(Long id);

    void rejectTenant(Long id);

    void updateTenantStatus(Long id, String status);

    void cancelTenant(Long id, String reason);

    Long createRenewOrder(Long tenantId, RenewDTO dto);

    TntOrder payOrder(Long orderId, String channel);

    PageResult<Map<String, Object>> orders(long current, long size, String status, Long tenantId, String keyword);

    List<TntPlan> plans();

    Long savePlan(Long id, PlanDTO dto);

    Map<String, Object> stats();
}
