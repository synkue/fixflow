package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("inv_material")
public class InvMaterial {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String materialNo;
    private String name;
    private Long categoryId;
    private String brand;
    private String model;
    private String spec;
    private String unit;
    private BigDecimal purchasePrice;
    private BigDecimal salePrice;
    private Integer safetyStock;
    private Long supplierId;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
