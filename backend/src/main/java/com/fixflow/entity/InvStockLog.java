package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
@TableName("inv_stock_log")
public class InvStockLog {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long materialId;
    private Long warehouseId;
    private String type;
    private Integer quantity;
    private Integer beforeQty;
    private Integer afterQty;
    private BigDecimal unitCost;
    private Long orderId;
    private String refNo;
    private String remark;
    private Long operatorId;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
