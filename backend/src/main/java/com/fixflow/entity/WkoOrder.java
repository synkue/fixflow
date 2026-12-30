package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("wko_order")
public class WkoOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String orderNo;
    private Long customerId;
    private String contactName;
    private String contactPhone;
    private Long deviceId;
    private String serviceAddress;
    private String faultCategory;
    private String faultDesc;
    private String priority;
    private String source;
    private OffsetDateTime appointmentTime;
    private Long technicianId;
    private Long creatorId;
    private BigDecimal estimatedAmount;
    private BigDecimal actualAmount;
    private String status;
    private OffsetDateTime slaDeadline;
    private OffsetDateTime completedAt;
    private OffsetDateTime closedAt;
    private String cancelReason;
    private String queryToken;
    private String rejectReason;
    private String signName;
    private OffsetDateTime signedAt;
    private Integer reviewInvited;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
