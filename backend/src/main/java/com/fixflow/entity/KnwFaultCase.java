package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("knw_fault_case")
public class KnwFaultCase {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long articleId;
    private String deviceType;
    private String brand;
    private String model;
    private String faultPhenomenon;
    private String diagnosis;
    private String solution;
    private String partsUsed;
    private Integer repairMinutes;
    private Long technicianId;
    private Long orderId;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
