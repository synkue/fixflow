package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("dsp_dispatch_record")
public class DspDispatchRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long technicianId;
    private String mode;
    private BigDecimal score;
    private String reason;
    private Long operatorId;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
