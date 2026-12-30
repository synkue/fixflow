package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("sys_operation_log")
public class SysOperationLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long userId;
    private String username;
    private String module;
    private String action;
    private String method;
    private String requestUri;
    private String requestMethod;
    private String params;
    private String ip;
    private Integer success;
    private String errorMsg;
    private Integer durationMs;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
