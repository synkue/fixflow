package com.fixflow.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class StockVO {
    private Long id;
    private Long materialId;
    private Long warehouseId;
    private String location;
    private Integer quantity;
    private String materialNo;
    private String materialName;
    private String spec;
    private String unit;
    private Integer safetyStock;
    private BigDecimal purchasePrice;
    private BigDecimal salePrice;
    private Long categoryId;
    private String warehouseName;
    private Boolean warning;
}
