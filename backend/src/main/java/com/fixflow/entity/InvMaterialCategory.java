package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("inv_material_category")
public class InvMaterialCategory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long parentId;
    private String name;
    private Integer sort;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
