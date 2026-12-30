package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record DeviceCategoryDTO(@NotBlank(message = "分类名称不能为空") String name,
                                String code,
                                Long parentId,
                                Integer sort) {
}
