package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("wko_order_status_log")
public class WkoOrderStatusLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private String fromStatus;
    private String toStatus;
    private Long operatorId;
    private String operatorName;
    private String reason;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
