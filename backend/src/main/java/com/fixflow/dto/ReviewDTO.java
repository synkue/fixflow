package com.fixflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReviewDTO(@NotNull(message = "工单不能为空") Long orderId,
                        @NotNull(message = "请评分") @Min(value = 1, message = "评分最低 1 星") @Max(value = 5, message = "评分最高 5 星") Integer ratingOverall,
                        @Min(value = 1, message = "评分最低 1 星") @Max(value = 5, message = "评分最高 5 星") Integer ratingAttitude,
                        @Min(value = 1, message = "评分最低 1 星") @Max(value = 5, message = "评分最高 5 星") Integer ratingQuality,
                        @Min(value = 1, message = "评分最低 1 星") @Max(value = 5, message = "评分最高 5 星") Integer ratingSpeed,
                        String content) {
}
