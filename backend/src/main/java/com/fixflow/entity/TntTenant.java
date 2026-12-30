package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("tnt_tenant")
public class TntTenant {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String name;
    private String code;
    private String logo;
    private String contactName;
    private String contactPhone;
    private String address;
    private String status;
    private Long planId;
    private OffsetDateTime planExpiresAt;
    private OffsetDateTime trialEndsAt;
    private Integer userLimit;
    private Integer storageLimitMb;
    private String remark;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
}
