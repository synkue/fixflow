package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@TableName("dsp_schedule")
public class DspSchedule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long technicianId;
    private LocalDate workDate;
    private String shift;
    private String area;
    private String remark;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
}
