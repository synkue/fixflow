package com.fixflow.security;

import com.fixflow.entity.SysMenu;
import com.fixflow.entity.SysRole;
import com.fixflow.mapper.SysMenuMapper;
import com.fixflow.mapper.SysRoleMapper;
import com.fixflow.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 根据用户与租户从数据库加载最新的角色与权限（不信任 Token 中的权限快照）。
 */
@Component
@RequiredArgsConstructor
public class LoginUserLoader {
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;

    public LoginUser load(Long userId, Long tenantId) {
        var user = userMapper.selectById(userId);
        if (user == null || user.getDeleted() != null && user.getDeleted() == 1) {
            return null;
        }
        if (!tenantId.equals(user.getTenantId())) {
            return null;
        }
        LoginUser loginUser = new LoginUser();
        loginUser.setUserId(user.getId());
        loginUser.setTenantId(user.getTenantId());
        loginUser.setUsername(user.getUsername());
        loginUser.setNickname(user.getNickname());
        loginUser.setPhone(user.getPhone());
        loginUser.setDeptId(user.getDeptId());
        loginUser.setPlatform(tenantId == 0L);

        List<SysRole> roles = roleMapper.selectByUserId(userId);
        List<String> roleKeys = new ArrayList<>();
        Set<String> perms = new HashSet<>();
        String bestScope = null;
        List<Long> roleIds = new ArrayList<>();
        for (SysRole role : roles) {
            roleKeys.add(role.getRoleKey());
            roleIds.add(role.getId());
            if ("ALL".equals(role.getDataScope())) {
                bestScope = "ALL";
            } else if ("DEPT_AND_CHILD".equals(role.getDataScope())) {
                if (bestScope == null || "DEPT".equals(bestScope) || "SELF".equals(bestScope)) {
                    bestScope = "DEPT_AND_CHILD";
                }
            } else if ("DEPT".equals(role.getDataScope())) {
                if (bestScope == null || "SELF".equals(bestScope)) {
                    bestScope = "DEPT";
                }
            } else if (bestScope == null) {
                bestScope = role.getDataScope();
            }
        }
        loginUser.setRoles(roleKeys);
        if (!roleIds.isEmpty()) {
            List<SysMenu> menus = menuMapper.selectByRoleIds(roleIds);
            for (SysMenu menu : menus) {
                if (menu.getPerms() != null && !menu.getPerms().isBlank()) {
                    perms.add(menu.getPerms());
                }
            }
        }
        loginUser.setPerms(perms);
        loginUser.setDataScope(bestScope == null ? "SELF" : bestScope);
        boolean onlyCustomer = roleKeys.size() == 1 && roleKeys.contains("CUSTOMER");
        loginUser.setCustomer(onlyCustomer);
        if (onlyCustomer) {
            loginUser.setDataScope("CUSTOMER");
        } else if (loginUser.isPlatform()) {
            loginUser.setDataScope("ALL");
        }
        return loginUser;
    }
}
