package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("ast_device_category")
public class AstDeviceCategory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long parentId;
    private String name;
    private String code;
    private Integer sort;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
