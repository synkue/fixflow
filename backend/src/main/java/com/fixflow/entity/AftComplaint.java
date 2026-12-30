package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("aft_complaint")
public class AftComplaint {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long customerId;
    private String title;
    private String content;
    private String status;
    private Long handlerId;
    private String handleResult;
    private OffsetDateTime handledAt;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
