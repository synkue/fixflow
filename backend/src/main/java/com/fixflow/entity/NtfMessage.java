package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("ntf_message")
public class NtfMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long userId;
    private String title;
    private String content;
    private String type;
    private String bizType;
    private Long bizId;
    private Integer isRead;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
