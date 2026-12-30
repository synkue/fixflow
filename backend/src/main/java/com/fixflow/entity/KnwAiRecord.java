package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("knw_ai_record")
public class KnwAiRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String scene;
    private String provider;
    private String model;
    private String requestSummary;
    private String responseSummary;
    private Integer success;
    private Integer durationMs;
    private Integer fallbackUsed;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
