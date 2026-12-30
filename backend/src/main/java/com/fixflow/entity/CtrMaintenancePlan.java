package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@TableName("ctr_maintenance_plan")
public class CtrMaintenancePlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long contractId;
    private Long customerId;
    private Long deviceId;
    private String title;
    private LocalDate planDate;
    private String cycle;
    private String status;
    private Long orderId;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
