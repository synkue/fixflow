package com.fixflow.security;

import lombok.Data;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Data
public class LoginUser {
    private Long userId;
    private Long tenantId;
    private String username;
    private String nickname;
    private String phone;
    private Long deptId;
    private List<String> roles;
    private Set<String> perms = new HashSet<>();
    /** 数据范围：ALL / DEPT_AND_CHILD / DEPT / SELF */
    private String dataScope = "SELF";
    private boolean platform;
    private boolean customer;

    public boolean hasRole(String roleKey) {
        return roles != null && roles.contains(roleKey);
    }

    public boolean hasPerm(String perm) {
        return platform || (perms != null && perms.contains(perm));
    }
}
