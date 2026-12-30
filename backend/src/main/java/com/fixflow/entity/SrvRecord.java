package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("srv_record")
public class SrvRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long technicianId;
    private String faultDiagnosis;
    private String repairSteps;
    private String result;
    private OffsetDateTime arrivalAt;
    private OffsetDateTime startAt;
    private OffsetDateTime finishAt;
    private OffsetDateTime leaveAt;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
}
