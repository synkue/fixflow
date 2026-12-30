package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;

@Data
@TableName("rpt_daily_statistics")
public class RptDailyStatistics {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private LocalDate statDate;
    private Integer newOrders;
    private Integer completedOrders;
    private Integer cancelledOrders;
    private BigDecimal revenue;
    private BigDecimal unpaidAmount;
    private BigDecimal avgSatisfaction;
    private BigDecimal repairCost;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
