package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("aft_follow_up")
public class AftFollowUp {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long customerId;
    private String method;
    private String content;
    private Integer satisfaction;
    private Long followBy;
    private String followByName;
    private OffsetDateTime followedAt;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
