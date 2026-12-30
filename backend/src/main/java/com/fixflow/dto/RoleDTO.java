package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record RoleDTO(@NotBlank(message = "角色编码不能为空") String roleKey,
                      @NotBlank(message = "角色名称不能为空") String roleName,
                      String dataScope,
                      String remark,
                      Integer status,
                      List<Long> menuIds) {
}
