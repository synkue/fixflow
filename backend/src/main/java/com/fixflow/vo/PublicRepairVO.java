package com.fixflow.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class PublicRepairVO {
    private String ticketNo;
    private String queryToken;
    private String status;
    private String statusLabel;
    private String message;
}
