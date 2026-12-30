package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.dto.MenuDTO;
import com.fixflow.entity.SysMenu;
import com.fixflow.entity.SysRoleMenu;
import com.fixflow.mapper.SysMenuMapper;
import com.fixflow.mapper.SysRoleMenuMapper;
import com.fixflow.service.SysMenuService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SysMenuServiceImpl implements SysMenuService {
    private final SysMenuMapper menuMapper;
    private final SysRoleMenuMapper roleMenuMapper;

    @Override
    public List<Map<String, Object>> tree() {
        List<SysMenu> menus = menuMapper.selectList(new LambdaQueryWrapper<SysMenu>().orderByAsc(SysMenu::getSort, SysMenu::getId));
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysMenu m : menus) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", m.getId());
            node.put("parentId", m.getParentId());
            node.put("name", m.getName());
            node.put("path", m.getPath());
            node.put("component", m.getComponent());
            node.put("perms", m.getPerms());
            node.put("type", m.getType());
            node.put("icon", m.getIcon());
            node.put("sort", m.getSort());
            node.put("visible", m.getVisible());
            node.put("status", m.getStatus());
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

    @Override
    public Long create(MenuDTO dto) {
        Long parentId = dto.parentId() == null ? 0L : dto.parentId();
        if (parentId != 0 && menuMapper.selectById(parentId) == null) {
            throw new BizException(400, "上级菜单不存在");
        }
        if (!List.of("DIR", "MENU", "BUTTON").contains(dto.type())) {
            throw new BizException(400, "菜单类型只能是 DIR / MENU / BUTTON");
        }
        SysMenu menu = new SysMenu();
        menu.setParentId(parentId);
        menu.setName(dto.name());
        menu.setPath(dto.path());
        menu.setComponent(dto.component());
        menu.setPerms(dto.perms());
        menu.setType(dto.type());
        menu.setIcon(dto.icon());
        menu.setSort(dto.sort() == null ? 0 : dto.sort());
        menu.setVisible(dto.visible() == null ? 1 : dto.visible());
        menu.setStatus(dto.status() == null ? 1 : dto.status());
        menuMapper.insert(menu);
        return menu.getId();
    }

    @Override
    public void update(Long id, MenuDTO dto) {
        SysMenu menu = menuMapper.selectById(id);
        if (menu == null) {
            throw BizException.notFound("菜单不存在");
        }
        Long parentId = dto.parentId() == null ? 0L : dto.parentId();
        if (id.equals(parentId)) {
            throw new BizException(400, "上级菜单不能是自身");
        }
        if (parentId != 0 && menuMapper.selectById(parentId) == null) {
            throw new BizException(400, "上级菜单不存在");
        }
        menu.setParentId(parentId);
        menu.setName(dto.name());
        menu.setPath(dto.path());
        menu.setComponent(dto.component());
        menu.setPerms(dto.perms());
        menu.setType(dto.type());
        menu.setIcon(dto.icon());
        if (dto.sort() != null) {
            menu.setSort(dto.sort());
        }
        if (dto.visible() != null) {
            menu.setVisible(dto.visible());
        }
        if (dto.status() != null) {
            menu.setStatus(dto.status());
        }
        menuMapper.updateById(menu);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Long children = menuMapper.selectCount(new LambdaQueryWrapper<SysMenu>().eq(SysMenu::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException(400, "存在子菜单，无法删除");
        }
        roleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getMenuId, id));
        if (menuMapper.deleteById(id) == 0) {
            throw BizException.notFound("菜单不存在");
        }
    }
}
