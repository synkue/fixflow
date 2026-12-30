package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record DeptDTO(@NotBlank(message = "部门名称不能为空") String name,
                      Long parentId,
                      String leader,
                      String phone,
                      Integer sort,
                      Integer status) {
}
