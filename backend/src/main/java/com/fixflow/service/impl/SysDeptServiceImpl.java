package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.dto.DeptDTO;
import com.fixflow.entity.SysDept;
import com.fixflow.entity.SysUser;
import com.fixflow.mapper.SysDeptMapper;
import com.fixflow.mapper.SysUserMapper;
import com.fixflow.service.SysDeptService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SysDeptServiceImpl implements SysDeptService {
    private final SysDeptMapper deptMapper;
    private final SysUserMapper userMapper;

    @Override
    public List<Map<String, Object>> tree() {
        List<SysDept> depts = deptMapper.selectList(
                new LambdaQueryWrapper<SysDept>().orderByAsc(SysDept::getSort, SysDept::getId));
        Map<Long, Map<String, Object>> nodes = new LinkedHashMap<>();
        for (SysDept d : depts) {
            Map<String, Object> node = new LinkedHashMap<>();
            node.put("id", d.getId());
            node.put("parentId", d.getParentId());
            node.put("name", d.getName());
            node.put("leader", d.getLeader());
            node.put("phone", d.getPhone());
            node.put("sort", d.getSort());
            node.put("status", d.getStatus());
            node.put("createdAt", d.getCreatedAt());
            node.put("children", new ArrayList<Map<String, Object>>());
            nodes.put(d.getId(), node);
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
    public Long create(DeptDTO dto) {
        Long parentId = dto.parentId() == null ? 0L : dto.parentId();
        if (parentId != 0 && deptMapper.selectById(parentId) == null) {
            throw new BizException(400, "上级部门不存在");
        }
        SysDept dept = new SysDept();
        dept.setParentId(parentId);
        dept.setName(dto.name());
        dept.setLeader(dto.leader());
        dept.setPhone(dto.phone());
        dept.setSort(dto.sort() == null ? 0 : dto.sort());
        dept.setStatus(dto.status() == null ? 1 : dto.status());
        deptMapper.insert(dept);
        return dept.getId();
    }

    @Override
    public void update(Long id, DeptDTO dto) {
        SysDept dept = deptMapper.selectById(id);
        if (dept == null) {
            throw BizException.notFound("部门不存在");
        }
        Long parentId = dto.parentId() == null ? 0L : dto.parentId();
        if (id.equals(parentId)) {
            throw new BizException(400, "上级部门不能是自身");
        }
        if (parentId != 0 && deptMapper.selectById(parentId) == null) {
            throw new BizException(400, "上级部门不存在");
        }
        dept.setParentId(parentId);
        dept.setName(dto.name());
        dept.setLeader(dto.leader());
        dept.setPhone(dto.phone());
        if (dto.sort() != null) {
            dept.setSort(dto.sort());
        }
        if (dto.status() != null) {
            dept.setStatus(dto.status());
        }
        deptMapper.updateById(dept);
    }

    @Override
    public void delete(Long id) {
        Long children = deptMapper.selectCount(new LambdaQueryWrapper<SysDept>().eq(SysDept::getParentId, id));
        if (children != null && children > 0) {
            throw new BizException(400, "存在下级部门，无法删除");
        }
        Long users = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getDeptId, id));
        if (users != null && users > 0) {
            throw new BizException(400, "部门下存在用户，无法删除");
        }
        if (deptMapper.deleteById(id) == 0) {
            throw BizException.notFound("部门不存在");
        }
    }
}
