package com.fixflow.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public record UserDTO(@NotBlank(message = "用户名不能为空") String username,
                      String password,
                      @NotBlank(message = "姓名不能为空") String nickname,
                      String phone,
                      String email,
                      Long deptId,
                      List<Long> roleIds,
                      Integer status) {
}
