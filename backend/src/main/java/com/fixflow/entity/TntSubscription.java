package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("tnt_subscription")
public class TntSubscription {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long planId;
    private String orderNo;
    private Integer periodMonths;
    private BigDecimal amount;
    private OffsetDateTime startAt;
    private OffsetDateTime endAt;
    private String status;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
