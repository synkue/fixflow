package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("cus_follow_record")
public class CusFollowRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long customerId;
    private String content;
    private OffsetDateTime nextFollowAt;
    private Long createdBy;
    private String createdByName;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
