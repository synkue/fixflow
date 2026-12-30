package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.ContractDTO;
import com.fixflow.dto.MaintenancePlanDTO;
import com.fixflow.entity.CtrContract;
import com.fixflow.entity.CtrMaintenancePlan;
import com.fixflow.vo.WarrantyCheckVO;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public interface ContractService {
    PageResult<Map<String, Object>> page(long current, long size, String keyword, String status, Long customerId);

    Map<String, Object> detail(Long id);

    Long create(ContractDTO dto);

    void update(Long id, ContractDTO dto);

    void activate(Long id);

    void terminate(Long id, String reason);

    void delete(Long id);

    List<CtrMaintenancePlan> plans(Long contractId, String status);

    Long createPlan(MaintenancePlanDTO dto);

    void completePlan(Long id);

    void cancelPlan(Long id);

    Long generateOrderForPlan(Long planId);

    WarrantyCheckVO warrantyCheck(Long deviceId, LocalDate date);

    /** 定时任务：将已到期合同置为 EXPIRED，返回处理数量。 */
    int expireContracts();

    /** 定时任务：查询 N 天内到期的有效合同。 */
    List<CtrContract> expiringContracts(int days);

    /** 定时任务：为到期保养计划自动生成工单，返回生成数量。 */
    int generateDuePlanOrders();
}
