package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("sys_login_log")
public class SysLoginLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String username;
    private String ip;
    private String userAgent;
    private Integer success;
    private String message;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
