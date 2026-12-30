package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record ArticleDTO(@NotBlank(message = "标题不能为空") String title,
                         String category,
                         String deviceType,
                         String faultPhenomenon,
                         String commonCauses,
                         String checkSteps,
                         String repairSolution,
                         String tools,
                         String recommendedParts,
                         String riskTips,
                         String applicableModels,
                         String tags,
                         Integer status) {
}
