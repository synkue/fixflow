package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("ast_device_history")
public class AstDeviceHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long deviceId;
    private Long orderId;
    private String type;
    private String summary;
    private Long technicianId;
    private OffsetDateTime occurredAt;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
