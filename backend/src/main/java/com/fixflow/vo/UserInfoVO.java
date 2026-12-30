package com.fixflow.vo;

import lombok.Data;

@Data
public class UserInfoVO {
    private Long userId;
    private Long tenantId;
    private String username;
    private String nickname;
    private String phone;
    private String email;
    private Long deptId;
    private String tenantName;
    private String tenantCode;
    private String tenantLogo;
    private String planName;
    private java.util.List<String> roles;
    private java.util.Set<String> perms;
    private java.util.List<MenuTreeVO> menus;
    private String dataScope;
    private boolean platform;
    private boolean customer;
}
