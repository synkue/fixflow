package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("fin_refund")
public class FinRefund {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long paymentId;
    private Long orderId;
    private String refundNo;
    private BigDecimal amount;
    private String reason;
    private String status;
    private String idempotencyKey;
    private Long operatorId;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
