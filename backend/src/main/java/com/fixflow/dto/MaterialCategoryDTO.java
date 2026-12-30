package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record MaterialCategoryDTO(@NotBlank(message = "分类名称不能为空") String name,
                                  Integer sort) {
}
