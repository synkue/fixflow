package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

public record MenuDTO(@NotBlank(message = "菜单名称不能为空") String name,
                      Long parentId,
                      String path,
                      String component,
                      String perms,
                      @NotBlank(message = "菜单类型不能为空") String type,
                      String icon,
                      Integer sort,
                      Integer visible,
                      Integer status) {
}
