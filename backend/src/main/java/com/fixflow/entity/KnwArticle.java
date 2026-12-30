package com.fixflow.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.OffsetDateTime;

@Data
@TableName("knw_article")
public class KnwArticle {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long tenantId;
    private String title;
    private String category;
    private String deviceType;
    private String faultPhenomenon;
    private String commonCauses;
    private String checkSteps;
    private String repairSolution;
    private String tools;
    private String recommendedParts;
    private String riskTips;
    private String applicableModels;
    private String tags;
    private Integer status;
    private Long createdBy;
    @TableField(fill = FieldFill.INSERT)
    private OffsetDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private OffsetDateTime updatedAt;
    @TableLogic
    private Integer deleted;
}
