package com.fixflow.vo;

import lombok.Data;

import java.time.LocalDate;

@Data
public class WarrantyCheckVO {
    private boolean covered;
    private String source;
    private String reason;
    private String contractNo;
    private LocalDate contractEndDate;
    private LocalDate deviceWarrantyEndDate;
}
