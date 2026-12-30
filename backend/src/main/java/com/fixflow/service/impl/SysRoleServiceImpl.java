package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.dto.RoleDTO;
import com.fixflow.entity.SysMenu;
import com.fixflow.entity.SysRole;
import com.fixflow.entity.SysRoleMenu;
import com.fixflow.entity.SysUserRole;
import com.fixflow.mapper.SysMenuMapper;
import com.fixflow.mapper.SysRoleMapper;
import com.fixflow.mapper.SysRoleMenuMapper;
import com.fixflow.mapper.SysUserRoleMapper;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.SysRoleService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SysRoleServiceImpl implements SysRoleService {
    private final SysRoleMapper roleMapper;
    private final SysRoleMenuMapper roleMenuMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysMenuMapper menuMapper;

    @Override
    public List<Map<String, Object>> list(String keyword) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<SysRole>().orderByAsc(SysRole::getId);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(SysRole::getRoleName, keyword).or().like(SysRole::getRoleKey, keyword));
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (SysRole role : roleMapper.selectList(wrapper)) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("id", role.getId());
            map.put("roleKey", role.getRoleKey());
            map.put("roleName", role.getRoleName());
            map.put("dataScope", role.getDataScope());
            map.put("status", role.getStatus());
            map.put("builtIn", role.getBuiltIn());
            map.put("remark", role.getRemark());
            map.put("createdAt", role.getCreatedAt());
            map.put("menuIds", roleMenuMapper.selectMenuIdsByRoleId(role.getId()));
            result.add(map);
        }
        return result;
    }

    @Override
    @Transactional
    public Long create(RoleDTO dto) {
        String roleKey = dto.roleKey().trim().toUpperCase();
        if (!roleKey.matches("^[A-Z][A-Z0-9_]{1,30}$")) {
            throw new BizException(400, "角色编码须以大写字母开头，仅包含大写字母、数字、下划线");
        }
        Long exists = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>().eq(SysRole::getRoleKey, roleKey));
        if (exists != null && exists > 0) {
            throw BizException.conflict("角色编码已存在");
        }
        SysRole role = new SysRole();
        role.setRoleKey(roleKey);
        role.setRoleName(dto.roleName());
        role.setDataScope(validScope(dto.dataScope()));
        role.setRemark(dto.remark());
        role.setStatus(dto.status() == null ? 1 : dto.status());
        role.setBuiltIn(0);
        roleMapper.insert(role);
        assignMenus(role.getId(), dto.menuIds());
        return role.getId();
    }

    private String validScope(String scope) {
        if (scope == null || scope.isBlank()) {
            return "SELF";
        }
        if (!List.of("ALL", "DEPT_AND_CHILD", "DEPT", "SELF", "CUSTOM").contains(scope)) {
            throw new BizException(400, "无效的数据范围");
        }
        return scope;
    }

    @Override
    @Transactional
    public void update(Long id, RoleDTO dto) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw BizException.notFound("角色不存在");
        }
        if (role.getBuiltIn() != null && role.getBuiltIn() == 1
                && !role.getRoleKey().equals(dto.roleKey().trim().toUpperCase())) {
            throw new BizException(400, "内置角色不允许修改角色编码");
        }
        String roleKey = dto.roleKey().trim().toUpperCase();
        Long exists = roleMapper.selectCount(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleKey, roleKey).ne(SysRole::getId, id));
        if (exists != null && exists > 0) {
            throw BizException.conflict("角色编码已存在");
        }
        role.setRoleKey(roleKey);
        role.setRoleName(dto.roleName());
        role.setDataScope(validScope(dto.dataScope()));
        role.setRemark(dto.remark());
        if (dto.status() != null) {
            role.setStatus(dto.status());
        }
        roleMapper.updateById(role);
        if (dto.menuIds() != null) {
            assignMenus(id, dto.menuIds());
        }
    }

    private void assignMenus(Long roleId, List<Long> menuIds) {
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, roleId));
        if (menuIds == null) {
            return;
        }
        Set<Long> validMenuIds = new HashSet<>();
        for (SysMenu m : menuMapper.selectList(null)) {
            validMenuIds.add(m.getId());
        }
        for (Long menuId : new LinkedHashSet<>(menuIds)) {
            if (!validMenuIds.contains(menuId)) {
                throw new BizException(400, "菜单不存在: " + menuId);
            }
            SysRoleMenu rm = new SysRoleMenu();
            rm.setRoleId(roleId);
            rm.setMenuId(menuId);
            roleMenuMapper.insert(rm);
        }
    }

    @Override
    @Transactional
    public void delete(Long id) {
        SysRole role = roleMapper.selectById(id);
        if (role == null) {
            throw BizException.notFound("角色不存在");
        }
        if (role.getBuiltIn() != null && role.getBuiltIn() == 1) {
            throw new BizException(400, "内置角色不允许删除");
        }
        long used = userRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getRoleId, id));
        if (used > 0) {
            throw new BizException(400, "该角色下存在用户，无法删除");
        }
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        roleMapper.deleteById(id);
    }

    @Override
    public List<Map<String, Object>> menuTree() {
        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSort, SysMenu::getId));
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : menus) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", m.getId());
            node.put("parentId", m.getParentId());
            node.put("name", m.getName());
            node.put("perms", m.getPerms());
            node.put("type", m.getType());
            node.put("path", m.getPath());
            node.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(m.getId(), node);
        }
        List<Map<String, Object>> roots = new ArrayList<>();
        for (Map<String, Object> node : nodes.values()) {
            Long parentId = (Long) node.get("parentId");
            if (parentId != null && parentId != 0 && nodes.containsKey(parentId)) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> children = (List<Map<String, Object>>) nodes.get(parentId).get("children");
                children.add(node);
            } else {
                roots.add(node);
            }
        }
        return roots;
    }
}
