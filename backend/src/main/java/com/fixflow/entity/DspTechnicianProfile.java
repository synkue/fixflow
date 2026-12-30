package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("dsp_technician_profile")
public class DspTechnicianProfile {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long userId;
    private String skills;
    private String skillLevel;
    private String serviceAreas;
    private BigDecimal lat;
    private BigDecimal lng;
    private String currentStatus;
    private Integer maxOrders;
    private BigDecimal rating;
    private Integer completedOrders;
    private Integer avgResponseMinutes;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
}
