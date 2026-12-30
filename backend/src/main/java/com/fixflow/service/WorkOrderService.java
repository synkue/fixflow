package com.fixflow.service;

import com.fixflow.common.PageResult;
import com.fixflow.dto.AssignDTO;
import com.fixflow.dto.PriorityDTO;
import com.fixflow.dto.ReasonDTO;
import com.fixflow.dto.WorkOrderCreateDTO;
import com.fixflow.entity.WkoOrder;

import java.time.OffsetDateTime;
import java.util.Map;

public interface WorkOrderService {
    PageResult<Map<String, Object>> page(long current, long size, String keyword, String status, String priority,
                                         Long technicianId, Long customerId, String source,
                                         OffsetDateTime start, OffsetDateTime end, Boolean mine);

    Map<String, Object> detail(Long id);

    WkoOrder requireVisible(Long id);

    Long create(WorkOrderCreateDTO dto);

    void updateInfo(Long id, WorkOrderCreateDTO dto);

    void audit(Long id);

    void assign(Long id, AssignDTO dto);

    void accept(Long id);

    void reject(Long id, ReasonDTO dto);

    void reassign(Long id, AssignDTO dto);

    void depart(Long id);

    void arrive(Long id);

    void requestQuote(Long id);

    void submitReview(Long id);

    void approveReview(Long id);

    void complete(Long id);

    void close(Long id);

    void cancel(Long id, ReasonDTO dto);

    void reopen(Long id, ReasonDTO dto);

    void updatePriority(Long id, PriorityDTO dto);

    /** 供财务等模块在事务内推进状态：必须匹配期望的当前状态，避免跳过业务流程。 */
    void systemTransition(Long orderId, String expectedFrom, String expectedTo, String reason);

    Long createMaintenanceOrder(Long customerId, Long deviceId, String title, String remark);
}
