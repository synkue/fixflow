package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("aft_review")
public class AftReview {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private Long orderId;
    private Long customerId;
    private Long technicianId;
    private Integer ratingOverall;
    private Integer ratingAttitude;
    private Integer ratingQuality;
    private Integer ratingSpeed;
    private String content;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
}
