package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@TableName("ctr_contract")
public class CtrContract {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String contractNo;
    private Long customerId;
    private String name;
    private String type;
    private BigDecimal amount;
    private LocalDate startDate;
    private LocalDate endDate;
    private String serviceScope;
    private Integer serviceTimes;
    private String serviceCycle;
    private String warrantyPolicy;
    private String attachmentUrl;
    private String status;
    private OffsetDateTime signedAt;
    private String remark;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
