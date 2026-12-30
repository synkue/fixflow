package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("fin_payment")
public class FinPayment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long quoteId;
    private String paymentNo;
    private BigDecimal amount;
    private String method;
    private String idempotencyKey;
    private String channelTradeNo;
    private String remark;
    private Long operatorId;
    private OffsetDateTime paidAt;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
