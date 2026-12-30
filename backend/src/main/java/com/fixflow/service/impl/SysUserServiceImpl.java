package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fixflow.common.BizException;
import com.fixflow.common.PageResult;
import com.fixflow.dto.UserDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class SysUserServiceImpl implements SysUserService {
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysUserRoleMapper userRoleMapper;
    private final SysDeptMapper deptMapper;
    private final TntTenantMapper tenantMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public PageResult<Map<String, Object>> page(long current, long size, String keyword, Integer status, Long deptId) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>().orderByDesc(SysUser::getCreatedAt);
        if (keyword != null && !keyword.isBlank()) {
            wrapper.and(w -> w.like(SysUser::getUsername, keyword).or().like(SysUser::getNickname, keyword)
                    .or().like(SysUser::getPhone, keyword));
        }
        if (status != null) {
            wrapper.eq(SysUser::getStatus, status);
        }
        if (deptId != null) {
            wrapper.eq(SysUser::getDeptId, deptId);
        }
        Page<SysUser> page = userMapper.selectPage(new Page<>(current, Math.min(size, 100)), wrapper);
        Map<Long, String> deptNames = new HashMap<>();
        for (SysDept d : deptMapper.selectList(null)) {
            deptNames.put(d.getId(), d.getName());
        }
        List<Map<String, Object>> records = new ArrayList<>();
        for (SysUser u : page.getRecords()) {
            records.add(toMap(u, deptNames));
        }
        return PageResult.of(records, page.getTotal(), page.getCurrent(), page.getSize());
    }

    private Map<String, Object> toMap(SysUser u, Map<Long, String> deptNames) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", u.getId());
        map.put("username", u.getUsername());
        map.put("nickname", u.getNickname());
        map.put("phone", u.getPhone());
        map.put("email", u.getEmail());
        map.put("deptId", u.getDeptId());
        map.put("deptName", u.getDeptId() == null ? null : deptNames.get(u.getDeptId()));
        map.put("status", u.getStatus());
        map.put("lastLoginAt", u.getLastLoginAt());
        map.put("createdAt", u.getCreatedAt());
        List<SysRole> roles = roleMapper.selectByUserId(u.getId());
        map.put("roleIds", roles.stream().map(SysRole::getId).toList());
        map.put("roleNames", roles.stream().map(SysRole::getRoleName).toList());
        return map;
    }

    @Override
    public Map<String, Object> detail(Long id) {
        SysUser u = userMapper.selectById(id);
        if (u == null) {
            throw BizException.notFound("用户不存在");
        }
        Map<Long, String> deptNames = new HashMap<>();
        for (SysDept d : deptMapper.selectList(null)) {
            deptNames.put(d.getId(), d.getName());
        }
        return toMap(u, deptNames);
    }

    @Override
    @Transactional
    public Long create(UserDTO dto) {
        String username = dto.username().trim();
        Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (exists != null && exists > 0) {
            throw BizException.conflict("用户名已存在");
        }
        TntTenant tenant = tenantMapper.selectById(SecurityUtils.tenantId());
        if (tenant != null && tenant.getUserLimit() != null) {
            long userCount = userMapper.selectCount(null);
            if (userCount >= tenant.getUserLimit()) {
                throw new BizException(400, "当前套餐用户数已达上限（" + tenant.getUserLimit() + "），请升级套餐");
            }
        }
        if (dto.password() == null || dto.password().length() < 6) {
            throw new BizException(400, "密码长度不能少于 6 位");
        }
        validateDept(dto.deptId());
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(dto.password()));
        user.setNickname(dto.nickname());
        user.setPhone(dto.phone());
        user.setEmail(dto.email());
        user.setDeptId(dto.deptId());
        user.setStatus(dto.status() == null ? 1 : dto.status());
        userMapper.insert(user);
        assignRoles(user.getId(), dto.roleIds());
        return user.getId();
    }

    @Override
    @Transactional
    public void update(Long id, UserDTO dto) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if (!user.getUsername().equals(dto.username().trim())) {
            Long exists = userMapper.selectCount(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, dto.username().trim()).ne(SysUser::getId, id));
            if (exists != null && exists > 0) {
                throw BizException.conflict("用户名已存在");
            }
            user.setUsername(dto.username().trim());
        }
        validateDept(dto.deptId());
        user.setNickname(dto.nickname());
        user.setPhone(dto.phone());
        user.setEmail(dto.email());
        user.setDeptId(dto.deptId());
        if (dto.status() != null) {
            if (id.equals(SecurityUtils.userId()) && dto.status() != 1) {
                throw new BizException(400, "不能禁用当前登录账号");
            }
            user.setStatus(dto.status());
        }
        if (dto.password() != null && !dto.password().isBlank()) {
            if (dto.password().length() < 6) {
                throw new BizException(400, "密码长度不能少于 6 位");
            }
            user.setPassword(passwordEncoder.encode(dto.password()));
        }
        userMapper.updateById(user);
        if (dto.roleIds() != null) {
            assignRoles(id, dto.roleIds());
        }
    }

    private void validateDept(Long deptId) {
        if (deptId != null && deptMapper.selectById(deptId) == null) {
            throw new BizException(400, "所属部门不存在");
        }
    }

    private void assignRoles(Long userId, List<Long> roleIds) {
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (roleIds == null) {
            return;
        }
        for (Long roleId : new LinkedHashSet<>(roleIds)) {
            SysRole role = roleMapper.selectById(roleId);
            if (role == null) {
                throw new BizException(400, "角色不存在: " + roleId);
            }
            SysUserRole ur = new SysUserRole();
            ur.setUserId(userId);
            ur.setRoleId(roleId);
            userRoleMapper.insert(ur);
        }
    }

    @Override
    @Transactional
    public void delete(Long id) {
        if (id.equals(SecurityUtils.userId())) {
            throw new BizException(400, "不能删除当前登录账号");
        }
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        userRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        userMapper.deleteById(id);
    }

    @Override
    public void resetPassword(Long id, String newPassword) {
        SysUser user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if (newPassword == null || newPassword.length() < 6) {
            throw new BizException(400, "密码长度不能少于 6 位");
        }
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }
}
