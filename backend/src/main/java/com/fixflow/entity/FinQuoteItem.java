package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("fin_quote_item")
public class FinQuoteItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long quoteId;
    private String feeType;
    private String name;
    private Long materialId;
    private BigDecimal quantity;
    private BigDecimal unitPrice;
    private BigDecimal amount;
    private String remark;
}
