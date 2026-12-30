package com.fixflow.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fixflow.common.BizException;
import com.fixflow.dto.ChangePasswordDTO;
import com.fixflow.dto.LoginDTO;
import com.fixflow.entity.*;
import com.fixflow.mapper.*;
import com.fixflow.security.JwtTokenProvider;
import com.fixflow.security.LoginUser;
import com.fixflow.security.LoginUserLoader;
import com.fixflow.security.SecurityUtils;
import com.fixflow.service.AuthService;
import com.fixflow.tenant.TenantContext;
import com.fixflow.vo.LoginVO;
import com.fixflow.vo.MenuTreeVO;
import com.fixflow.vo.UserInfoVO;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
    private final TntTenantMapper tenantMapper;
    private final TntPlanMapper planMapper;
    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;
    private final SysLoginLogMapper loginLogMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final LoginUserLoader loginUserLoader;
    private final StringRedisTemplate redisTemplate;

    @Value("${fixflow.login.max-failures:5}")
    private int maxFailures;
    @Value("${fixflow.login.lock-minutes:10}")
    private int lockMinutes;

    @Override
    public LoginVO login(LoginDTO dto, String ip, String userAgent) {
        String tenantCode = dto.tenantCode() == null ? "" : dto.tenantCode().trim().toLowerCase();
        String username = dto.username().trim();
        TntTenant tenant = null;
        Long tenantId;
        if ("platform".equals(tenantCode)) {
            tenantId = 0L;
        } else {
            tenant = tenantMapper.selectOne(new LambdaQueryWrapper<TntTenant>().eq(TntTenant::getCode, tenantCode));
            if (tenant == null) {
                throw new BizException(400, "企业编码或用户名或密码错误");
            }
            if ("PENDING".equals(tenant.getStatus())) {
                throw new BizException(400, "企业尚未通过审核，请联系平台运营人员");
            }
            if ("DISABLED".equals(tenant.getStatus())) {
                throw new BizException(400, "企业已被禁用，请联系平台运营人员");
            }
            if ("CANCELLED".equals(tenant.getStatus())) {
                throw new BizException(400, "企业已注销，无法登录");
            }
            if ("REJECTED".equals(tenant.getStatus())) {
                throw new BizException(400, "企业入驻审核未通过，请联系平台运营人员");
            }
            if (tenant.getPlanExpiresAt() != null && tenant.getPlanExpiresAt().isBefore(OffsetDateTime.now())) {
                if (!"EXPIRED".equals(tenant.getStatus())) {
                    tenant.setStatus("EXPIRED");
                    tenantMapper.updateById(tenant);
                }
                throw new BizException(400, "企业服务已到期，请联系平台续费");
            }
            tenantId = tenant.getId();
        }

        String failKey = "login:fail:" + tenantId + ":" + username;
        String failCount = redisTemplate.opsForValue().get(failKey);
        if (failCount != null && Integer.parseInt(failCount) >= maxFailures) {
            throw new BizException(400, "登录失败次数过多，请 " + lockMinutes + " 分钟后再试");
        }

        TenantContext.set(tenantId);
        try {
            SysUser user = userMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getUsername, username).last("limit 1"));
            if (user == null || !passwordEncoder.matches(dto.password(), user.getPassword())) {
                Long count = redisTemplate.opsForValue().increment(failKey);
                if (count != null && count == 1L) {
                    redisTemplate.expire(failKey, Duration.ofMinutes(lockMinutes));
                }
                writeLoginLog(tenantId, username, ip, userAgent, 0, "用户名或密码错误");
                throw new BizException(400, "用户名或密码错误");
            }
            if (user.getStatus() == null || user.getStatus() != 1) {
                writeLoginLog(tenantId, username, ip, userAgent, 0, "账号已禁用");
                throw new BizException(400, "账号已被禁用，请联系管理员");
            }
            redisTemplate.delete(failKey);
            user.setLastLoginAt(OffsetDateTime.now());
            userMapper.updateById(user);
            writeLoginLog(tenantId, username, ip, userAgent, 1, "登录成功");

            LoginUser loginUser = loginUserLoader.load(user.getId(), tenantId);
            if (loginUser == null) {
                throw new BizException(400, "账号状态异常");
            }
            String token = tokenProvider.generate(loginUser);
            UserInfoVO info = buildUserInfo(loginUser, tenant);
            return new LoginVO(token, tokenProvider.getExpireSeconds(), info);
        } finally {
            TenantContext.clear();
        }
    }

    private void writeLoginLog(Long tenantId, String username, String ip, String userAgent, int success, String message) {
        SysLoginLog log = new SysLoginLog();
        log.setTenantId(tenantId);
        log.setUsername(username);
        log.setIp(ip);
        log.setUserAgent(userAgent != null && userAgent.length() > 280 ? userAgent.substring(0, 280) : userAgent);
        log.setSuccess(success);
        log.setMessage(message);
        loginLogMapper.insert(log);
    }

    @Override
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        try {
            Claims claims = tokenProvider.parse(token);
            long ttl = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (ttl > 0 && claims.getId() != null) {
                redisTemplate.opsForValue().set("auth:blacklist:" + claims.getId(), "1", Duration.ofMillis(ttl));
            }
        } catch (Exception ignored) {
            // 无效 token 直接忽略
        }
    }

    @Override
    public UserInfoVO currentUserInfo() {
        LoginUser loginUser = SecurityUtils.current();
        TntTenant tenant = loginUser.getTenantId() > 0 ? tenantMapper.selectById(loginUser.getTenantId()) : null;
        return buildUserInfo(loginUser, tenant);
    }

    private UserInfoVO buildUserInfo(LoginUser loginUser, TntTenant tenant) {
        UserInfoVO vo = new UserInfoVO();
        vo.setUserId(loginUser.getUserId());
        vo.setTenantId(loginUser.getTenantId());
        vo.setUsername(loginUser.getUsername());
        vo.setNickname(loginUser.getNickname());
        vo.setPhone(loginUser.getPhone());
        vo.setDeptId(loginUser.getDeptId());
        vo.setRoles(loginUser.getRoles());
        vo.setPerms(loginUser.getPerms());
        vo.setDataScope(loginUser.getDataScope());
        vo.setPlatform(loginUser.isPlatform());
        vo.setCustomer(loginUser.isCustomer());
        if (tenant != null) {
            vo.setTenantName(tenant.getName());
            vo.setTenantCode(tenant.getCode());
            vo.setTenantLogo(tenant.getLogo());
            if (tenant.getPlanId() != null) {
                TntPlan plan = planMapper.selectById(tenant.getPlanId());
                if (plan != null) {
                    vo.setPlanName(plan.getName());
                }
            }
        } else {
            vo.setTenantName("FixFlow 平台");
            vo.setTenantCode("platform");
        }
        SysUser user = userMapper.selectById(loginUser.getUserId());
        if (user != null) {
            vo.setEmail(user.getEmail());
        }
        vo.setMenus(buildMenus(loginUser));
        return vo;
    }

    private List<MenuTreeVO> buildMenus(LoginUser loginUser) {
        if (loginUser.isPlatform() && !loginUser.getRoles().contains("SUPER_ADMIN") && !loginUser.getRoles().contains("OPERATOR")) {
            return new ArrayList<>();
        }
        List<SysRole> roles = roleMapper.selectByUserId(loginUser.getUserId());
        List<Long> roleIds = roles.stream().filter(r -> r.getStatus() != null && r.getStatus() == 1).map(SysRole::getId).toList();
        if (roleIds.isEmpty()) {
            return new ArrayList<>();
        }
        List<SysMenu> menus = menuMapper.selectByRoleIds(roleIds);
        Map<Long, MenuTreeVO> map = new LinkedHashMap<>();
        for (SysMenu m : menus) {
            if ("BUTTON".equals(m.getType())) {
                continue;
            }
            MenuTreeVO node = new MenuTreeVO();
            node.setId(m.getId());
            node.setParentId(m.getParentId());
            node.setName(m.getName());
            node.setPath(m.getPath());
            node.setComponent(m.getComponent());
            node.setPerms(m.getPerms());
            node.setType(m.getType());
            node.setIcon(m.getIcon());
            node.setSort(m.getSort());
            node.setVisible(m.getVisible());
            map.put(m.getId(), node);
        }
        List<MenuTreeVO> roots = new ArrayList<>();
        for (MenuTreeVO node : map.values()) {
            if (node.getParentId() != null && node.getParentId() != 0 && map.containsKey(node.getParentId())) {
                map.get(node.getParentId()).getChildren().add(node);
            } else if (node.getParentId() == null || node.getParentId() == 0) {
                roots.add(node);
            }
        }
        // 如果子菜单存在但父目录不可见，仍保证挂到根
        Set<Long> attached = new HashSet<>();
        for (MenuTreeVO r : roots) {
            attachIds(r, attached);
        }
        for (MenuTreeVO node : map.values()) {
            if (!attached.contains(node.getId()) && node.getParentId() != 0 && !map.containsKey(node.getParentId())) {
                roots.add(node);
            }
        }
        sortMenus(roots);
        return roots;
    }

    private void attachIds(MenuTreeVO node, Set<Long> attached) {
        attached.add(node.getId());
        for (MenuTreeVO child : node.getChildren()) {
            attachIds(child, attached);
        }
    }

    private void sortMenus(List<MenuTreeVO> list) {
        list.sort(Comparator.comparing(m -> m.getSort() == null ? 0 : m.getSort()));
        for (MenuTreeVO m : list) {
            sortMenus(m.getChildren());
        }
    }

    @Override
    public void changePassword(ChangePasswordDTO dto) {
        LoginUser loginUser = SecurityUtils.current();
        SysUser user = userMapper.selectById(loginUser.getUserId());
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if (!passwordEncoder.matches(dto.oldPassword(), user.getPassword())) {
            throw new BizException(400, "原密码不正确");
        }
        user.setPassword(passwordEncoder.encode(dto.newPassword()));
        userMapper.updateById(user);
    }
}
