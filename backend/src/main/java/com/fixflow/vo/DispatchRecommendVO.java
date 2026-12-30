package com.fixflow.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Data
public class DispatchRecommendVO {
    private Long technicianId;
    private String technicianName;
    private String phone;
    private String skills;
    private String skillLevel;
    private String serviceAreas;
    private String currentStatus;
    private BigDecimal rating;
    private Integer activeOrders;
    private Integer maxOrders;
    private BigDecimal score;
    private List<String> breakdown = new ArrayList<>();
    private String suggestion;
}
